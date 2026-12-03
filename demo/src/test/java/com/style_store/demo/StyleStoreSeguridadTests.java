package com.style_store.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.style_store.demo.Repository.UsuarioRepository;
import com.style_store.demo.model.Usuario;
import com.style_store.demo.service.TiendaService;

/**
 * Pruebas funcionales del Proyecto Final (se ejecutan con H2 en memoria, ver src/test/resources).
 * Usuarios de prueba que crea DataLoader: admin@stylestore.com / admin123 (ADMINISTRADOR)
 * y vendedor1@stylestore.com / vendedor1 (VENDEDOR).
 */
@SpringBootTest
class StyleStoreSeguridadTests {

    private static final Pattern TOKEN = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"");

    @Autowired WebApplicationContext contexto;
    @Autowired UsuarioRepository usuarios;
    @Autowired TiendaService tienda;

    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    private String token(String correo, String clave) throws Exception {
        String json = "{\"correo\":\"" + correo + "\",\"contrasena\":\"" + clave + "\"}";
        String cuerpo = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Matcher m = TOKEN.matcher(cuerpo);
        assertTrue(m.find(), "La respuesta debe incluir el token");
        return m.group(1);
    }

    // P1 - Inicio de sesión correcto
    @Test
    void loginValidoAutenticaYRedirigeAlPanel() throws Exception {
        mvc.perform(formLogin("/login").user("correo", "admin@stylestore.com").password("contrasena", "admin123"))
                .andExpect(authenticated())
                .andExpect(redirectedUrl("/admin/productos"));
    }

    // P2 - Inicio de sesión con contraseña incorrecta
    @Test
    void loginInvalidoNoAutentica() throws Exception {
        mvc.perform(formLogin("/login").user("correo", "admin@stylestore.com").password("contrasena", "incorrecta"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    // P3 - Ruta protegida sin sesión redirige al login
    @Test
    void adminSinSesionRedirigeAlLogin() throws Exception {
        mvc.perform(get("/admin/usuarios"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));
    }

    // P4 - Autorización por rol: el vendedor no entra al panel admin
    @Test
    void vendedorNoPuedeEntrarAlPanelAdmin() throws Exception {
        mvc.perform(get("/admin/usuarios").with(user("vendedor1@stylestore.com").roles("VENDEDOR")))
                .andExpect(status().isForbidden());
    }

    // P5 - Autorización por rol: el administrador sí entra
    @Test
    void adminPuedeEntrarAlPanelAdmin() throws Exception {
        mvc.perform(get("/admin/usuarios").with(user("admin@stylestore.com").roles("ADMINISTRADOR")))
                .andExpect(status().isOk());
    }

    // P6 - El vendedor puede ver ventas pero no eliminarlas
    @Test
    void vendedorVeVentasPeroNoLasElimina() throws Exception {
        var vendedor = user("vendedor1@stylestore.com").roles("VENDEDOR");
        mvc.perform(get("/ventas").with(vendedor)).andExpect(status().isOk());
        mvc.perform(post("/ventas/1/eliminar").with(vendedor).with(csrf())).andExpect(status().isForbidden());
    }

    // P7 - Catálogo público sin iniciar sesión
    @Test
    void catalogoEsPublico() throws Exception {
        mvc.perform(get("/productos")).andExpect(status().isOk());
    }

    // P8 - JWT: la API rechaza peticiones sin token
    @Test
    void apiSinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/productos")).andExpect(status().isUnauthorized());
    }

    // P9 - JWT: token inválido
    @Test
    void apiConTokenFalsoDevuelve401() throws Exception {
        mvc.perform(get("/api/productos").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    // P10 - JWT: login con credenciales incorrectas
    @Test
    void apiLoginConClaveIncorrectaDevuelve401() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@stylestore.com\",\"contrasena\":\"mal\"}"))
                .andExpect(status().isUnauthorized());
    }

    // P11 - JWT: cualquier rol lee, solo ADMINISTRADOR escribe
    @Test
    void apiRespetaRolesDentroDelToken() throws Exception {
        String tokenAdmin = token("admin@stylestore.com", "admin123");
        String tokenVendedor = token("vendedor1@stylestore.com", "vendedor1");
        String productoInvalido = "{\"nombre\":\"x\",\"precio\":-5,\"stock\":-1,\"talla\":\"\",\"imagen\":\"\"}";

        mvc.perform(get("/api/productos").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk());
        mvc.perform(get("/api/productos").header("Authorization", "Bearer " + tokenVendedor))
                .andExpect(status().isOk());
        mvc.perform(post("/api/productos").header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON).content(productoInvalido))
                .andExpect(status().isForbidden());
        // Administrador: pasa la seguridad, pero Spring Validator rechaza el cuerpo inválido
        mvc.perform(post("/api/productos").header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON).content(productoInvalido))
                .andExpect(status().isBadRequest());
    }

    // P11b - GET /api/usuarios: solo ADMINISTRADOR (no expone contraseñas)
    @Test
    void apiUsuariosSoloParaAdministrador() throws Exception {
        String tokenAdmin = token("admin@stylestore.com", "admin123");
        String tokenVendedor = token("vendedor1@stylestore.com", "vendedor1");
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + tokenVendedor))
                .andExpect(status().isForbidden());
        String cuerpo = mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertTrue(cuerpo.contains("admin@stylestore.com"));
        assertTrue(!cuerpo.contains("contrasena") && !cuerpo.contains("$2a$"));
    }

    // P12 - Las contraseñas se guardan cifradas con BCrypt
    @Test
    void contrasenasEstanCifradas() {
        Usuario admin = usuarios.findByCorreoIgnoreCase("admin@stylestore.com").orElseThrow();
        assertTrue(TiendaService.esBcrypt(admin.getContrasena()));
        assertTrue(!admin.getContrasena().contains("admin123"));
    }

    // P13 - Regla de negocio: venta con stock insuficiente
    @Test
    void ventaConStockInsuficienteLanzaError() {
        Usuario vendedor = tienda.buscarUsuarioPorCorreo("vendedor1@stylestore.com").orElseThrow();
        Long productoId = tienda.listarProductos().get(0).getId();
        var ex = assertThrows(IllegalArgumentException.class,
                () -> tienda.registrarVenta(vendedor.getId(), Map.of("cant_" + productoId, "9999")));
        assertTrue(ex.getMessage().startsWith("Stock insuficiente"));
    }

    // P14 - Registrar y eliminar una venta devuelve el stock
    @Test
    void eliminarVentaDevuelveElStock() {
        Usuario vendedor = tienda.buscarUsuarioPorCorreo("vendedor1@stylestore.com").orElseThrow();
        var producto = tienda.listarProductos().stream().filter(p -> p.getStock() >= 2).findFirst().orElseThrow();
        int stockInicial = producto.getStock();

        var venta = tienda.registrarVenta(vendedor.getId(), Map.of("cant_" + producto.getId(), "2"));
        assertEquals(stockInicial - 2, tienda.buscarPorId(producto.getId()).orElseThrow().getStock());

        tienda.eliminarVenta(venta.getId());
        assertEquals(stockInicial, tienda.buscarPorId(producto.getId()).orElseThrow().getStock());
        assertNotNull(venta.getId());
    }
}
