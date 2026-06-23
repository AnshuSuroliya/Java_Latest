package com.rapidx.audit.controller;

import com.rapidx.audit.entity.AuditLog;
import com.rapidx.audit.repository.AuditLogRepository;
import com.rapidx.audit.specification.AuditLogSpecification;
import com.rapidx.common.dto.ApiResponse;
import com.rapidx.common.dto.PageResponse;
import com.rapidx.common.exception.ResourceNotFoundException;
import com.rapidx.common.util.DateUtils;
import com.rapidx.common.util.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/audit")
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;

    public AuditLogController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AuditLog>> createAuditLog(@RequestBody AuditLog auditLog) {
        // Using common-lib: DateUtils for timestamp handling
        if (auditLog.getTimestamp() == null) {
            auditLog.setTimestamp(DateUtils.now());
        }

        // Using common-lib: StringUtils for validation
        if (StringUtils.isEmpty(auditLog.getAction())) {
            throw new IllegalArgumentException("Action cannot be empty");
        }

        AuditLog saved = auditLogRepository.save(auditLog);

        // Using common-lib: ApiResponse for consistent response format
        return new ResponseEntity<>(
            ApiResponse.success("Audit log created successfully", saved),
            HttpStatus.CREATED
        );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<AuditLog>>> getAllAuditLogs(@PageableDefault(size = 20) Pageable pageable) {
        Page<AuditLog> logs = auditLogRepository.findAll(pageable);

        // Using common-lib: PageResponse for consistent pagination format
        PageResponse<AuditLog> pageResponse = PageResponse.<AuditLog>builder()
                .content(logs.getContent())
                .pageNumber(logs.getNumber())
                .pageSize(logs.getSize())
                .totalElements(logs.getTotalElements())
                .totalPages(logs.getTotalPages())
                .first(logs.isFirst())
                .last(logs.isLast())
                .build();

        return ResponseEntity.ok(ApiResponse.success("Audit logs retrieved successfully", pageResponse));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AuditLog>> getAuditLogById(@PathVariable String id) {
        // Using common-lib: ResourceNotFoundException for consistent error handling
        AuditLog log = auditLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AuditLog", "id", id));

        return ResponseEntity.ok(ApiResponse.success("Audit log found", log));
    }

    @GetMapping("/filter")
    public ResponseEntity<Page<AuditLog>> filterAuditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String details,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        Specification<AuditLog> spec = AuditLogSpecification.filterLogs(action, username, details);
        Page<AuditLog> logs = auditLogRepository.findAll(spec, pageable);
        return ResponseEntity.ok(logs);
    }

    @PutMapping("/{id}")
    public ResponseEntity<AuditLog> updateAuditLog(@PathVariable String id, @RequestBody AuditLog auditLogDetails) {
        return auditLogRepository.findById(id)
                .map(existingLog -> {
                    if (auditLogDetails.getAction() != null) {
                        existingLog.setAction(auditLogDetails.getAction());
                    }
                    if (auditLogDetails.getUsername() != null) {
                        existingLog.setUsername(auditLogDetails.getUsername());
                    }
                    if (auditLogDetails.getDetails() != null) {
                        existingLog.setDetails(auditLogDetails.getDetails());
                    }
                    if (auditLogDetails.getTimestamp() != null) {
                        existingLog.setTimestamp(auditLogDetails.getTimestamp());
                    }
                    AuditLog updated = auditLogRepository.save(existingLog);
                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAuditLog(@PathVariable String id) {
        return auditLogRepository.findById(id)
                .map(log -> {
                    auditLogRepository.delete(log);
                    return ResponseEntity.noContent().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
