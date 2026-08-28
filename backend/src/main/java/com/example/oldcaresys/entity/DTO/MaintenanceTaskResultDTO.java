package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

/** 数据维护任务单次执行结果。 */
@Schema(description = "系统维护任务执行结果")
public record MaintenanceTaskResultDTO(
        @Schema(description = "实际执行的标准任务编码") String taskCode,
        @Schema(description = "本次处理数量", example = "7") int processedCount,
        @Schema(description = "执行时间，Asia/Shanghai") LocalDateTime executedAt) {
}
