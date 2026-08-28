package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.*;
import com.example.oldcaresys.service.MemberAppointmentService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** 会员端体检套餐、时段和本人预约接口。 */
@Validated
@RestController
@RequestMapping("/api/member/appointments")
public class MemberAppointmentApi {
    private final MemberAppointmentService service;
    public MemberAppointmentApi(MemberAppointmentService service){this.service=service;}
    @GetMapping("/packages") public JsonResult<List<AppointmentPackageDTO>> packages(@RequestParam(required=false) String keyword){return JsonResult.ok(service.packages(keyword,AudienceUtils.get()));}
    @GetMapping("/packages/{packageId}") public JsonResult<AppointmentPackageDTO> packageDetail(@PathVariable Long packageId){return JsonResult.ok(service.packageDetail(packageId,AudienceUtils.get()));}
    @GetMapping("/packages/{packageId}/slots") public JsonResult<List<AppointmentSlotDTO>> slots(@PathVariable Long packageId,
            @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date){return JsonResult.ok(service.slots(packageId,date,AudienceUtils.get()));}
    @GetMapping public JsonResult<PageInfo<AppointmentDetailDTO>> mine(@RequestParam(required=false) String status,
            @RequestParam(defaultValue="1") @Min(1) int pageNum,@RequestParam(defaultValue="10") @Min(1) @Max(100) int pageSize){return JsonResult.ok(service.mine(status,pageNum,pageSize,AudienceUtils.get()));}
    @GetMapping("/archived") public JsonResult<PageInfo<AppointmentDetailDTO>> archived(@RequestParam(required=false) String status,
            @RequestParam(defaultValue="1") @Min(1) int pageNum,@RequestParam(defaultValue="10") @Min(1) @Max(100) int pageSize){return JsonResult.ok(service.archived(status,pageNum,pageSize,AudienceUtils.get()));}
    @GetMapping("/{appointmentId}") public JsonResult<AppointmentDetailDTO> detail(@PathVariable Long appointmentId){return JsonResult.ok(service.detail(appointmentId,AudienceUtils.get()));}
    @OperationLog(value="提交体检预约",logResult=true)
    @PostMapping public JsonResult<AppointmentCreateResultDTO> create(@Valid @RequestBody CreateAppointmentDTO dto){return JsonResult.ok(service.create(dto,AudienceUtils.get()));}
    @OperationLog(value="取消体检预约",targetIdEl="#appointmentId",logResult=true)
    @PostMapping("/{appointmentId}/cancel") public JsonResult<AppointmentCancelResultDTO> cancel(@PathVariable Long appointmentId,@Valid @RequestBody CancelAppointmentDTO dto){return JsonResult.ok(service.cancel(appointmentId,dto,AudienceUtils.get()));}
}
