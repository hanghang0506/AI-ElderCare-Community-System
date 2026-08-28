package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.AdminAppointmentStatusDTO;
import com.example.oldcaresys.entity.DTO.AppointmentDetailDTO;
import com.example.oldcaresys.service.AdminAppointmentService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

/** 管理端预约查询和状态流转接口。 */
@Validated @RestController @RequestMapping("/api/admin/appointments")
public class AdminAppointmentApi {
    private final AdminAppointmentService service;public AdminAppointmentApi(AdminAppointmentService s){service=s;}
    @GetMapping public JsonResult<PageInfo<AppointmentDetailDTO>> list(@RequestParam(required=false) String keyword,@RequestParam(required=false) String status,
            @RequestParam(required=false) Long packageId,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue="1") @Min(1) int pageNum,@RequestParam(defaultValue="10") @Min(1) @Max(100) int pageSize){return JsonResult.ok(service.list(keyword,status,packageId,date,pageNum,pageSize,AudienceUtils.get()));}
    @GetMapping("/archived") public JsonResult<PageInfo<AppointmentDetailDTO>> archived(@RequestParam(required=false) String keyword,@RequestParam(required=false) String status,
            @RequestParam(required=false) Long packageId,@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue="1") @Min(1) int pageNum,@RequestParam(defaultValue="10") @Min(1) @Max(100) int pageSize){return JsonResult.ok(service.archived(keyword,status,packageId,date,pageNum,pageSize,AudienceUtils.get()));}
    @GetMapping("/{id}") public JsonResult<AppointmentDetailDTO> detail(@PathVariable Long id){return JsonResult.ok(service.detail(id,AudienceUtils.get()));}
    @OperationLog(value="推进体检预约状态",targetIdEl="#id",logResult=true) @PatchMapping("/{id}/status") public JsonResult<AppointmentDetailDTO> status(@PathVariable Long id,@Valid @RequestBody AdminAppointmentStatusDTO dto){return JsonResult.ok(service.updateStatus(id,dto.status(),AudienceUtils.get()));}
}
