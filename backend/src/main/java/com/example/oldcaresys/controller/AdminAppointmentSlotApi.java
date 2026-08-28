package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AppointmentSlotDTO;
import com.example.oldcaresys.entity.DTO.BatchGenerateSlotsDTO;
import com.example.oldcaresys.entity.DTO.AdminSlotStatusDTO;
import com.example.oldcaresys.service.AdminAppointmentSlotService;
import com.example.oldcaresys.util.AudienceUtils;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

/** 管理端预约时段接口。 */
@RestController @RequestMapping("/api/admin/appointment-packages/{packageId}/slots")
public class AdminAppointmentSlotApi {
    private final AdminAppointmentSlotService service;public AdminAppointmentSlotApi(AdminAppointmentSlotService s){service=s;}
    @GetMapping public JsonResult<List<AppointmentSlotDTO>> list(@PathVariable Long packageId,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date){return JsonResult.ok(service.list(packageId,date,AudienceUtils.get()));}
    @OperationLog(value="批量生成预约时段",targetIdEl="#packageId",logResult=true) @PostMapping("/batch") public JsonResult<Integer> generate(@PathVariable Long packageId,@Valid @RequestBody BatchGenerateSlotsDTO dto){return JsonResult.ok(service.generate(packageId,dto,AudienceUtils.get()));}
    @OperationLog(value="修改预约时段状态",targetIdEl="#slotId") @PatchMapping("/{slotId}/status") public JsonResult<Boolean> status(@PathVariable Long packageId,@PathVariable Long slotId,@Valid @RequestBody AdminSlotStatusDTO dto){return JsonResult.ok(service.updateStatus(packageId,slotId,dto.status(),AudienceUtils.get()));}
}
