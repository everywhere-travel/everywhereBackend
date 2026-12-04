package com.everywhere.backend.service;

import com.everywhere.backend.mapper.CotizacionMapper;
import com.everywhere.backend.model.dto.chat.ChatMessageRequestDTO;
import com.everywhere.backend.model.dto.chat.ChatMessageResponseDTO;
import com.everywhere.backend.model.entity.Cotizacion;
import com.everywhere.backend.model.entity.EstadoCotizacion;
import com.everywhere.backend.model.entity.Personas;
import com.everywhere.backend.repository.CotizacionRepository;
import com.everywhere.backend.repository.DetalleCotizacionRepository;
import com.everywhere.backend.service.impl.AsistenteServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AsistenteServiceTest {

    @Mock
    private CotizacionRepository cotizacionRepository;

    @Mock
    private DetalleCotizacionRepository detalleCotizacionRepository;

    @Mock
    private CotizacionMapper cotizacionMapper;

    @Mock
    private AnalyticsService analyticsService;

    @Mock
    private FinOpsCostService finOpsCostService;

    @InjectMocks
    private AsistenteServiceImpl asistenteService;

    private Cotizacion cotizacionBarata;
    private Cotizacion cotizacionCara;

    @BeforeEach
    void setUp() {
        EstadoCotizacion estado = new EstadoCotizacion();
        estado.setId(1);
        estado.setDescripcion("Pendiente");

        Personas persona1 = new Personas();
        persona1.setId(10);

        Personas persona2 = new Personas();
        persona2.setId(20);

        cotizacionBarata = new Cotizacion();
        cotizacionBarata.setId(1);
        cotizacionBarata.setCodigoCotizacion("COT-001");
        cotizacionBarata.setNombreCotizacion("Vuelo Lima - Cusco");
        cotizacionBarata.setOrigenDestino("Cusco");
        cotizacionBarata.setMoneda("USD");
        cotizacionBarata.setEstadoCotizacion(estado);
        cotizacionBarata.setPersonas(persona1);
        cotizacionBarata.setFechaEmision(LocalDateTime.now().minusDays(5));
        cotizacionBarata.setFechaVencimiento(LocalDateTime.now().plusDays(3));

        cotizacionCara = new Cotizacion();
        cotizacionCara.setId(2);
        cotizacionCara.setCodigoCotizacion("COT-002");
        cotizacionCara.setNombreCotizacion("Paquete Cancún All Inclusive");
        cotizacionCara.setOrigenDestino("Cancún");
        cotizacionCara.setMoneda("USD");
        cotizacionCara.setEstadoCotizacion(estado);
        cotizacionCara.setPersonas(persona2);
        cotizacionCara.setCantAdultos(2);
        cotizacionCara.setCantNinos(1);
        cotizacionCara.setFechaEmision(LocalDateTime.now().minusDays(2));
        cotizacionCara.setFechaVencimiento(LocalDateTime.now().plusDays(4));
    }

    @Test
    void should_ReturnMostExpensiveQuote_When_AskedForCotizacionMasCara() {
        when(cotizacionRepository.findAll()).thenReturn(List.of(cotizacionBarata, cotizacionCara));
        
        // Simular totales: Cotización 1 = $350.00, Cotización 2 = $9,450.00
        Object[] row1 = new Object[]{1, new BigDecimal("350.00"), new BigDecimal("350.00")};
        Object[] row2 = new Object[]{2, new BigDecimal("9450.00"), new BigDecimal("9450.00")};
        when(detalleCotizacionRepository.findTotalesPorCotizacion()).thenReturn(List.of(row1, row2));

        when(cotizacionMapper.resolveClienteInfo(anyList())).thenReturn(Map.of(
                10, new CotizacionMapper.ClienteInfo("Carlos Mendoza", "12345678"),
                20, new CotizacionMapper.ClienteInfo("Empresa Sol S.A.C.", "20501234567")
        ));

        ChatMessageRequestDTO request = ChatMessageRequestDTO.builder()
                .message("¿Cuál es la cotización más cara que tenemos?")
                .build();

        ChatMessageResponseDTO response = asistenteService.procesarMensaje(request);

        assertNotNull(response);
        assertNotNull(response.getReply());
        assertTrue(response.getReply().contains("COT-002"), "Debe mencionar el código COT-002");
        assertTrue(response.getReply().contains("Paquete Cancún"), "Debe mencionar el paquete");
        assertTrue(response.getReply().contains("9,450.00"), "Debe mostrar el monto exacto");
        assertTrue(response.getReply().contains("Empresa Sol S.A.C."), "Debe mencionar al cliente");
        assertNotNull(response.getSuggestions());
        assertFalse(response.getSuggestions().isEmpty());
    }

    @Test
    void should_ReturnCheapestQuote_When_AskedForCotizacionMasEconomica() {
        when(cotizacionRepository.findAll()).thenReturn(List.of(cotizacionBarata, cotizacionCara));
        
        Object[] row1 = new Object[]{1, new BigDecimal("350.00"), new BigDecimal("350.00")};
        Object[] row2 = new Object[]{2, new BigDecimal("9450.00"), new BigDecimal("9450.00")};
        when(detalleCotizacionRepository.findTotalesPorCotizacion()).thenReturn(List.of(row1, row2));

        ChatMessageRequestDTO request = ChatMessageRequestDTO.builder()
                .message("dame la cotización más económica o barata")
                .build();

        ChatMessageResponseDTO response = asistenteService.procesarMensaje(request);

        assertNotNull(response);
        assertTrue(response.getReply().contains("COT-001"));
        assertTrue(response.getReply().contains("350.00"));
    }

    @Test
    void should_ReturnCommercialFollowupTemplate_When_AskedForRedaccion() {
        when(cotizacionRepository.findAll()).thenReturn(List.of(cotizacionBarata));

        ChatMessageRequestDTO request = ChatMessageRequestDTO.builder()
                .message("ayúdame a redactar un mensaje de seguimiento para un cliente")
                .build();

        ChatMessageResponseDTO response = asistenteService.procesarMensaje(request);

        assertNotNull(response);
        assertTrue(response.getReply().contains("Plantilla de Seguimiento Comercial"));
        assertTrue(response.getReply().contains("EveryWhere Travel"));
    }
    @Test
    void should_JoinVisibleParts_When_GeminiIncludesThought() {
        String json = """
                {"candidates":[{"content":{"parts":[
                  {"text":"Primera "},
                  {"thought":true,"text":"Razonamiento interno"},
                  {"text":"segunda","thought":false}
                ]}}]}
                """;

        String texto = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                asistenteService, "extraerTextoDeGemini", json);

        assertEquals("Primera segunda", texto);
    }

    @Test
    void should_ReturnNull_When_GeminiOnlyIncludesThought() {
        String texto = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                asistenteService, "extraerTextoDeGemini",
                "{\"candidates\":[{\"content\":{\"parts\":[{\"thought\":true,\"text\":\"Interno\"}]}}]}");
        assertNull(texto);
    }

    @Test
    void should_ReuseLocalData_WithinCacheLifetime() {
        when(cotizacionRepository.findAll()).thenReturn(List.of());
        ChatMessageRequestDTO request = ChatMessageRequestDTO.builder().message("total").build();

        String primera = asistenteService.procesarMensaje(request).getReply();
        String segunda = asistenteService.procesarMensaje(request).getReply();

        assertEquals(primera, segunda);
        org.mockito.Mockito.verify(cotizacionRepository).findAll();
        org.mockito.Mockito.verify(cotizacionRepository).findCotizacionesSinLiquidacion();
        org.mockito.Mockito.verify(cotizacionRepository).findCotizacionesSinDocumentoCobranza();
        org.mockito.Mockito.verify(detalleCotizacionRepository).findTotalesPorCotizacion();
        org.mockito.Mockito.verify(cotizacionMapper).resolveClienteInfo(anyList());
    }

    @Test
    void should_ReloadData_When_CacheExpires() throws Exception {
        when(cotizacionRepository.findAll()).thenReturn(List.of());
        ChatMessageRequestDTO request = ChatMessageRequestDTO.builder().message("total").build();
        asistenteService.procesarMensaje(request);
        Object cache = org.springframework.test.util.ReflectionTestUtils.getField(asistenteService, "contextoCache");
        assertNotNull(cache);
        java.lang.reflect.RecordComponent[] components = cache.getClass().getRecordComponents();
        Object[] values = new Object[components.length];
        Class<?>[] types = new Class<?>[components.length];
        for (int i = 0; i < components.length; i++) {
            types[i] = components[i].getType();
            java.lang.reflect.Method accessor = components[i].getAccessor();
            accessor.setAccessible(true);
            values[i] = accessor.invoke(cache);
        }
        values[0] = System.currentTimeMillis() - 60_001L;
        java.lang.reflect.Constructor<?> constructor = cache.getClass().getDeclaredConstructor(types);
        constructor.setAccessible(true);
        org.springframework.test.util.ReflectionTestUtils.setField(
                asistenteService, "contextoCache", constructor.newInstance(values));

        asistenteService.procesarMensaje(request);

        org.mockito.Mockito.verify(cotizacionRepository, org.mockito.Mockito.times(2)).findAll();
        org.mockito.Mockito.verify(detalleCotizacionRepository, org.mockito.Mockito.times(2)).findTotalesPorCotizacion();
    }

    @Test
    void should_DeclareNoUpcomingExpirations_InContext() {
        cotizacionBarata.setFechaVencimiento(LocalDateTime.now().minusHours(1));
        when(cotizacionRepository.findAll()).thenReturn(List.of(cotizacionBarata));
        Object cache = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                asistenteService, "obtenerContextoCache");
        String contexto = org.springframework.test.util.ReflectionTestUtils.invokeMethod(cache, "contexto");

        assertNotNull(contexto);
        assertTrue(contexto.contains("• Cotizaciones próximas a vencer (7 días): 0"));
        assertTrue(contexto.contains("• No hay cotizaciones próximas a vencer en los próximos 7 días."));
        assertTrue(contexto.contains("• Fecha y hora actual: " + LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {
            "redactar seguimiento de la cotización más cara",
            "redactar seguimiento de la última cotización",
            "redactar seguimiento de la cotización reciente",
            "redactar seguimiento cot-002"
    })
    void should_PersonalizeFollowup_ForRequestedQuote(String mensaje) {
        when(cotizacionRepository.findAll()).thenReturn(List.of(cotizacionBarata, cotizacionCara));
        when(detalleCotizacionRepository.findTotalesPorCotizacion()).thenReturn(List.of(
                new Object[]{1, new BigDecimal("350.00"), BigDecimal.ZERO},
                new Object[]{2, new BigDecimal("9450.00"), BigDecimal.ZERO}));
        when(cotizacionMapper.resolveClienteInfo(anyList())).thenReturn(Map.of(
                20, new CotizacionMapper.ClienteInfo("CLIENTE_TEST", null)));

        String reply = asistenteService.procesarMensaje(
                ChatMessageRequestDTO.builder().message(mensaje).build()).getReply();

        assertTrue(reply.contains("Plantilla de Seguimiento Comercial"));
        assertTrue(reply.contains("COT-002"));
        assertTrue(reply.contains("CLIENTE_TEST"));
        assertTrue(reply.contains(cotizacionCara.getOrigenDestino()));
        assertTrue(reply.contains("USD 9,450.00"));
        assertFalse(reply.contains("COT-001"));
    }

    @Test
    void should_PrioritizeExplicitCode_OverMostExpensiveQuote() {
        when(cotizacionRepository.findAll()).thenReturn(List.of(cotizacionBarata, cotizacionCara));
        String reply = asistenteService.procesarMensaje(ChatMessageRequestDTO.builder()
                .message("redactar seguimiento COT-001 en lugar de la más cara").build()).getReply();
        assertTrue(reply.contains("Plantilla de Seguimiento Comercial"));
        assertTrue(reply.contains("COT-001"));
        assertFalse(reply.contains("COT-002"));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {429, 503})
    void should_RetryTransientGeminiError_ThenReturnGeneratedText(int status) {
        verifyGeminiAttempts(status, true);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {400, 429, 503})
    void should_FallbackAfterAllowedAttempts_WhenGeminiKeepsFailing(int status) {
        verifyGeminiAttempts(status, false);
    }

    private void verifyGeminiAttempts(int status, boolean succeedsOnRetry) {
        org.springframework.web.client.RestClient client = org.mockito.Mockito.mock(
                org.springframework.web.client.RestClient.class);
        org.springframework.web.client.RestClient.Builder builder = org.mockito.Mockito.mock(
                org.springframework.web.client.RestClient.Builder.class, org.mockito.Mockito.RETURNS_SELF);
        org.springframework.web.client.RestClient.RequestBodyUriSpec spec = org.mockito.Mockito.mock(
                org.springframework.web.client.RestClient.RequestBodyUriSpec.class, org.mockito.Mockito.RETURNS_SELF);
        org.springframework.web.client.RestClient.ResponseSpec response = org.mockito.Mockito.mock(
                org.springframework.web.client.RestClient.ResponseSpec.class);
        when(builder.build()).thenReturn(client);
        when(client.post()).thenReturn(spec);
        when(spec.retrieve()).thenReturn(response);
        org.springframework.web.client.HttpStatusCodeException error = status == 503
                ? org.springframework.web.client.HttpServerErrorException.create(
                        org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "TEST", null, new byte[0], null)
                : org.springframework.web.client.HttpClientErrorException.create(
                        org.springframework.http.HttpStatus.valueOf(status), "TEST", null, new byte[0], null);
        if (succeedsOnRetry) {
            when(response.body(String.class)).thenThrow(error).thenReturn(
                    "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"RESPUESTA_TEST\"}]}}]}");
        } else {
            when(response.body(String.class)).thenThrow(error);
        }
        org.springframework.test.util.ReflectionTestUtils.setField(asistenteService, "geminiApiKey", "TEST_PLACEHOLDER");
        try (org.mockito.MockedStatic<org.springframework.web.client.RestClient> factory =
                     org.mockito.Mockito.mockStatic(org.springframework.web.client.RestClient.class)) {
            factory.when(org.springframework.web.client.RestClient::builder).thenReturn(builder);
            String reply = asistenteService.procesarMensaje(
                    ChatMessageRequestDTO.builder().message("total").build()).getReply();
            if (succeedsOnRetry) {
                assertEquals("RESPUESTA_TEST", reply);
                org.mockito.Mockito.verify(finOpsCostService, org.mockito.Mockito.never()).registrarFallbackGemini();
            } else {
                assertTrue(reply.contains("Resumen Financiero"));
                org.mockito.Mockito.verify(finOpsCostService).registrarFallbackGemini();
            }
            org.mockito.Mockito.verify(client, org.mockito.Mockito.times(status == 400 ? 1 : 2)).post();
        }
    }

}
