package com.example.compras.controller;

import java.io.IOException;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import com.example.compras.dto.CompraDTO;
import com.example.compras.exception.CompraNoEncontradaException;
import com.example.compras.model.Compra;
import com.example.compras.model.EstadoCompra;
import com.example.compras.service.CompraService;

import cl.transbank.common.IntegrationApiKeys;
import cl.transbank.common.IntegrationCommerceCodes;
import cl.transbank.common.IntegrationType;
import cl.transbank.webpay.common.WebpayOptions;
import cl.transbank.webpay.webpayplus.WebpayPlus;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/compras/webpay")
public class WebpayController {

    private final CompraService compraService;

    private final WebpayPlus.Transaction tx = new WebpayPlus.Transaction(
        new WebpayOptions(IntegrationCommerceCodes.WEBPAY_PLUS,
                          IntegrationApiKeys.WEBPAY,
                          IntegrationType.TEST));

    @Value("${webpay.return-url}")
    private String returnUrl;

    @Value("${frontend.url}")
    private String frontendUrl;

    public WebpayController(CompraService compraService){
        this.compraService = compraService;
    }

    /*##-------------------------------1) INICIAR PAGO-------------------------------##*/
    //React llama aqui con los datos del formulario. Devuelve la url y el token de Webpay.
    @PostMapping("/iniciar")
    public ResponseEntity<Map<String, Object>> iniciar(@Valid @RequestBody CompraDTO dto){
        Compra compra = compraService.crearPendiente(dto);

        int monto = (int) Math.round(compra.getTotal());
        if (monto <= 0) {
            compraService.cambiarEstado(compra.getId(), EstadoCompra.ANULADA);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El total de la compra debe ser mayor a 0");
        }

        try {
            String buyOrder = "ORD-" + compra.getId();           //maximo 26 caracteres
            String sessionId = "USR-" + compra.getUsuarioId();   //maximo 61 caracteres

            var resp = tx.create(buyOrder, sessionId, monto, returnUrl);
            compraService.asignarToken(compra.getId(), resp.getToken());

            return ResponseEntity.ok(Map.of(
                "url", resp.getUrl(),
                "token", resp.getToken(),
                "compraId", compra.getId()));
        } catch (Exception e) {
            compraService.cambiarEstado(compra.getId(), EstadoCompra.ANULADA);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo iniciar el pago con Transbank");
        }
    }

    /*##-------------------------------2) CONFIRMAR PAGO-------------------------------##*/
    //Transbank redirige el navegador del usuario aqui al terminar (GET normalmente, POST por si acaso).
    //IMPORTANTE: este endpoint debe ser publico (sin JWT) porque lo llama el navegador desde Webpay.
    @GetMapping("/confirmar")
    public void confirmarGet(@RequestParam(name = "token_ws", required = false) String tokenWs,
                             @RequestParam(name = "TBK_TOKEN", required = false) String tbkToken,
                             HttpServletResponse response) throws IOException {
        confirmar(tokenWs, tbkToken, response);
    }

    @PostMapping("/confirmar")
    public void confirmarPost(@RequestParam(name = "token_ws", required = false) String tokenWs,
                              @RequestParam(name = "TBK_TOKEN", required = false) String tbkToken,
                              HttpServletResponse response) throws IOException {
        confirmar(tokenWs, tbkToken, response);
    }

    private void confirmar(String tokenWs, String tbkToken, HttpServletResponse response) throws IOException {
        if (tbkToken != null || tokenWs == null) {
            String token = tbkToken != null ? tbkToken : tokenWs;
            Long compraId = null;
            try {
                Compra c = compraService.obtenerPorToken(token);
                compraId = c.getId();
                if (c.getEstado() == EstadoCompra.PENDIENTE) {
                    compraService.cambiarEstado(c.getId(), EstadoCompra.ANULADA);
                }
            } catch (CompraNoEncontradaException ignorada) {
            }
            redirigirFallo(response, compraId, "El pago fue cancelado o se agoto el tiempo para pagar.");
            return;
        }

        Compra compra;
        try {
            compra = compraService.obtenerPorToken(tokenWs);
        } catch (CompraNoEncontradaException e) {
            redirigirFallo(response, null, "No se encontro la compra asociada al pago.");
            return;
        }

        if (compra.getEstado() != EstadoCompra.PENDIENTE) {
            if (compra.getEstado() == EstadoCompra.PAGADA) redirigirExito(response, compra.getId());
            else redirigirFallo(response, compra.getId(), "El pago no fue aprobado.");
            return;
        }

        try {
            var result = tx.commit(tokenWs);
            boolean autorizado = "AUTHORIZED".equals(result.getStatus())
                    && result.getResponseCode() == 0
                    && result.getAmount() == Math.round(compra.getTotal());
            if (autorizado) {
                compraService.cambiarEstado(compra.getId(), EstadoCompra.PAGADA);
                redirigirExito(response, compra.getId());
            } else {
                compraService.cambiarEstado(compra.getId(), EstadoCompra.RECHAZADA);
                redirigirFallo(response, compra.getId(), "El banco rechazo el pago. Intenta con otra tarjeta.");
            }
        } catch (Exception e) {
            compraService.cambiarEstado(compra.getId(), EstadoCompra.RECHAZADA);
            redirigirFallo(response, compra.getId(), "No se pudo confirmar el pago con Transbank.");
        }
    }

    private void redirigirExito(HttpServletResponse response, Long compraId) throws IOException {
        String url = UriComponentsBuilder.fromUriString(frontendUrl)
            .path("/compraExito")
            .queryParam("compraId", compraId)
            .build().encode().toUriString();
        response.sendRedirect(url);
    }

    private void redirigirFallo(HttpServletResponse response, Long compraId, String mensaje) throws IOException {
        UriComponentsBuilder b = UriComponentsBuilder.fromUriString(frontendUrl).path("/compraFallo");
        if (compraId != null) b.queryParam("compraId", compraId);
        b.queryParam("error", mensaje);
        response.sendRedirect(b.build().encode().toUriString());
    }
}