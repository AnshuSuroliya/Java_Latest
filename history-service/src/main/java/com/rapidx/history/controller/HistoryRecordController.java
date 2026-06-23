package com.rapidx.history.controller;

import com.rapidx.history.entity.HistoryRecord;
import com.rapidx.history.repository.HistoryRecordRepository;
import com.rapidx.common.dto.ApiResponse;
import com.rapidx.common.util.DateUtils;
import com.rapidx.common.util.JsonUtils;
import com.rapidx.common.util.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/history")
public class HistoryRecordController {

    private static final Logger log = LoggerFactory.getLogger(HistoryRecordController.class);
    private final HistoryRecordRepository historyRecordRepository;

    public HistoryRecordController(HistoryRecordRepository historyRecordRepository) {
        this.historyRecordRepository = historyRecordRepository;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<HistoryRecord>> createHistoryRecord(@RequestBody HistoryRecord record) {
        // Using common-lib: StringUtils for validation
        if (StringUtils.isEmpty(record.getEventType())) {
            throw new IllegalArgumentException("Event type cannot be empty");
        }

        // Using common-lib: DateUtils for timestamp handling
        if (record.getCreatedAt() == null) {
            record.setCreatedAt(DateUtils.nowUtc());
        }

        // Using common-lib: JsonUtils to validate payload is valid JSON
        if (StringUtils.isNotEmpty(record.getPayload())) {
            try {
                // Validate JSON format
                JsonUtils.fromJson(record.getPayload(), Object.class);
                log.info("Payload validated: {}", StringUtils.truncate(record.getPayload(), 100));
            } catch (Exception e) {
                throw new IllegalArgumentException("Payload must be valid JSON format");
            }
        }

        HistoryRecord saved = historyRecordRepository.save(record);

        // Using common-lib: ApiResponse for consistent response format
        return new ResponseEntity<>(
            ApiResponse.success("History record created at " + DateUtils.toDateTimeString(saved.getCreatedAt()), saved),
            HttpStatus.CREATED
        );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<HistoryRecord>>> getAllHistoryRecords() {
        List<HistoryRecord> records = historyRecordRepository.findAll();

        // Using common-lib: ApiResponse for consistent response format
        String message = String.format("Retrieved %d history records", records.size());
        return ResponseEntity.ok(ApiResponse.success(message, records));
    }
}
