package ru.sberbank.dttk.scheduler.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ru.sberbank.dttk.scheduler.dto.AckItem;
import ru.sberbank.dttk.scheduler.dto.LeaseFilter;
import ru.sberbank.dttk.scheduler.dto.NackItem;
import ru.sberbank.dttk.scheduler.dto.NewTask;
import ru.sberbank.dttk.scheduler.service.TaskService;
import ru.sberbank.dttk.schedulerlib.openapi.api.V1Api;
import ru.sberbank.dttk.schedulerlib.openapi.model.*;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Task queue REST API.
 */
@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TaskController implements V1Api {

    TaskService taskService;
    ObjectMapper objectMapper;

    /**
     * Enqueue tasks.
     */
    @Override
    public ResponseEntity<EnqueueResponse> enqueue(@Valid EnqueueRequest request) {
        var in = request.getTasks();
        List<NewTask> toInsert = new ArrayList<>(in.size());
        for (EnqueueTask t : in) {
            var json = toJson(t.getPayload());
            toInsert.add(new NewTask(
                    t.getId(),
                    t.getPriority() != null ? t.getPriority() : 0,
                    t.getType(),
                    t.getMaxAttempts(),
                    t.getVisibleAfter() != null ? t.getVisibleAfter() : OffsetDateTime.now(),
                    json
            ));
        }
        List<UUID> ids = taskService.enqueue(toInsert);
        return ResponseEntity.status(HttpStatus.CREATED).body(new EnqueueResponse().ids(ids));
    }

    /**
     * Lease tasks for a worker.
     */
    @Override
    public ResponseEntity<LeaseResponse> lease(@Valid LeaseRequest request) {
        var f = request.getFilter();
        LeaseFilter filter = (f != null && f.getType() != null && !f.getType().isEmpty())
                ? new LeaseFilter(f.getType())
                : null;

        var res = taskService.lease(
                request.getWorkerId(),
                request.getBatchSize(),
                java.time.Duration.ofSeconds(request.getLeaseTtlSec()),
                filter
        );

        var out = res.items().stream()
                .map(t -> new ru.sberbank.dttk.schedulerlib.openapi.model.TaskDto()
                        .taskId(t.taskId())
                        .type(t.type())
                        .priority(t.priority())
                        .payloadJson(t.payloadJson())
                        .leaseId(t.leaseId()))
                .toList();

        return ResponseEntity.ok(new LeaseResponse()
                .items(out)
                .blockedExists(res.blockedExists()));
    }

    /**
     * Acknowledge tasks.
     */
    @Override
    public ResponseEntity<Void> ack(@Valid AckRequest request) {
        var items = request.getItems().stream().map(this::toServiceAckItem).toList();
        taskService.ack(request.getWorkerId(), items);
        return ResponseEntity.noContent().build();
    }

    /**
     * Negative-ack tasks.
     */
    @Override
    public ResponseEntity<Void> nack(@Valid NackRequest request) {
        var items = request.getItems().stream().map(this::toServiceNackItem).toList();
        taskService.nack(request.getWorkerId(), items);
        return ResponseEntity.noContent().build();
    }

    private String toJson(@Nullable Object payload) {
        if (payload == null) return "null";
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize payload", e);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "payload: invalid JSON object");
        }
    }

    private AckItem toServiceAckItem(AckItemDto dto) {
        return new AckItem(dto.getTaskId(), dto.getLeaseId());
    }

    private NackItem toServiceNackItem(NackItemDto dto) {
        return new NackItem(
                dto.getTaskId(),
                dto.getLeaseId(),
                dto.getErrorCode(),
                dto.getErrorMessage(),
                dto.getRetryAt()
        );
    }
}
