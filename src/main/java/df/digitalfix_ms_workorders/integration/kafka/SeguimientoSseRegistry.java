package df.digitalfix_ms_workorders.integration.kafka;

import df.digitalfix_ms_workorders.dto.Portal.SeguimientoOrdenResponse;
import df.digitalfix_ms_workorders.dto.event.WorkOrderKafkaEvent;
import df.digitalfix_ms_workorders.service.PortalExternoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Mantiene conexiones SSE activas por orden de trabajo y las actualiza en tiempo real
 * cuando Kafka entrega eventos en {@code workorders.events}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeguimientoSseRegistry {

    private static final long SSE_TIMEOUT_MS = 30 * 60 * 1000L;

    private final Map<Long, CopyOnWriteArrayList<SseEmitter>> emittersPorOrden = new ConcurrentHashMap<>();
    private final PortalExternoService portalExternoService;

    public SseEmitter suscribir(Long idOrdenTrabajo) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emittersPorOrden.computeIfAbsent(idOrdenTrabajo, k -> new CopyOnWriteArrayList<>()).add(emitter);

        Runnable cleanup = () -> remover(idOrdenTrabajo, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(e -> cleanup.run());

        try {
            SeguimientoOrdenResponse inicial = portalExternoService.seguimientoPorId(idOrdenTrabajo);
            emitter.send(SseEmitter.event().name("estado").data(inicial));
        } catch (Exception e) {
            cleanup.run();
        }
        return emitter;
    }

    public void notificarActualizacion(Long idOrdenTrabajo) {
        List<SseEmitter> lista = emittersPorOrden.get(idOrdenTrabajo);
        if (lista == null || lista.isEmpty()) {
            return;
        }
        try {
            SeguimientoOrdenResponse estado = portalExternoService.seguimientoPorId(idOrdenTrabajo);
            for (SseEmitter emitter : lista) {
                try {
                    emitter.send(SseEmitter.event().name("estado").data(estado));
                } catch (IOException | IllegalStateException ex) {
                    remover(idOrdenTrabajo, emitter);
                }
            }
        } catch (Exception e) {
            log.warn("No se pudo enviar actualización SSE para OT #{}: {}", idOrdenTrabajo, e.getMessage());
        }
    }

    private void remover(Long idOrdenTrabajo, SseEmitter emitter) {
        List<SseEmitter> lista = emittersPorOrden.get(idOrdenTrabajo);
        if (lista != null) {
            lista.remove(emitter);
            if (lista.isEmpty()) {
                emittersPorOrden.remove(idOrdenTrabajo);
            }
        }
    }

    @Component
    @RequiredArgsConstructor
    @ConditionalOnProperty(name = "digitalfix.kafka.enabled", havingValue = "true", matchIfMissing = true)
    public static class KafkaSeguimientoConsumer {

        private final SeguimientoSseRegistry registry;

        @KafkaListener(
                topics = "${kafka.topics.workorders-events:workorders.events}",
                groupId = "ms-workorders-seguimiento-sse"
        )
        public void onWorkOrderEvent(WorkOrderKafkaEvent evento) {
            if (evento != null && evento.getOrderId() != null) {
                registry.notificarActualizacion(evento.getOrderId());
            }
        }
    }
}

