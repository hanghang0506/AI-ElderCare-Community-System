package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 会员录入健康数据参数；userId 和 BMI 均由后端确定。 */
@Schema(description = "健康记录录入请求；用户 ID 从 JWT 取得，BMI 由后端计算")
public record CreateHealthRecordDTO(
        @Schema(description = "收缩压（mmHg）", example = "120")
        @Min(value = 50, message = "收缩压不能低于50mmHg")
        @Max(value = 260, message = "收缩压不能高于260mmHg") Integer systolic,
        @Schema(description = "舒张压（mmHg）", example = "80")
        @Min(value = 30, message = "舒张压不能低于30mmHg")
        @Max(value = 180, message = "舒张压不能高于180mmHg") Integer diastolic,
        @Schema(description = "血糖（mmol/L）", example = "5.6")
        @DecimalMin(value = "1.0", message = "血糖不能低于1.0mmol/L")
        @DecimalMax(value = "50.0", message = "血糖不能高于50.0mmol/L") BigDecimal bloodSugar,
        @Schema(description = "心率（次/分）", example = "72")
        @Min(value = 30, message = "心率不能低于30次/分")
        @Max(value = 220, message = "心率不能高于220次/分") Integer heartRate,
        @Schema(description = "体重（kg）", example = "65.5", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "体重不能为空")
        @DecimalMin(value = "20.0", message = "体重不能低于20.0kg")
        @DecimalMax(value = "300.0", message = "体重不能高于300.0kg") BigDecimal weight,
        @Schema(description = "备注", example = "早晨空腹测量")
        @Size(max = 500, message = "备注不能超过500字") String memo,
        @Schema(description = "实际测量时间，不传时由后端使用当前时间", example = "2026-08-22T08:30:00")
        @PastOrPresent(message = "记录时间不能晚于当前时间") LocalDateTime recordedAt) { }
