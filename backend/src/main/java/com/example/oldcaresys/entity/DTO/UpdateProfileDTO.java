package com.example.oldcaresys.entity.DTO;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** 个人中心允许修改的白名单字段。null 表示本次不修改。 */
@Schema(description = "个人资料修改请求；不传或 null 表示本次不修改该字段")
public record UpdateProfileDTO(
        @Schema(description = "真实姓名", example = "张三")
        @Size(min = 1, max = 50, message = "真实姓名长度必须为1到50位") String realName,
        @Schema(description = "性别：M/F/MALE/FEMALE/OTHER", example = "MALE")
        @Pattern(regexp = "(?i)M|F|MALE|FEMALE|OTHER",
                message = "性别只能是M、F、MALE、FEMALE或OTHER") String gender,
        @Schema(description = "出生日期", example = "1955-06-15")
        @PastOrPresent(message = "出生日期不能晚于今天") LocalDate birthDate,
        @Schema(description = "身高（cm）", example = "170.0")
        @DecimalMin(value = "50.0", message = "身高不能低于50cm")
        @DecimalMax(value = "250.0", message = "身高不能高于250cm") BigDecimal height,
        @Schema(description = "紧急联系人手机号", example = "13900139000")
        @Pattern(regexp = "1[3-9]\\d{9}", message = "紧急联系人手机号格式不正确") String emergencyContact) {
}
