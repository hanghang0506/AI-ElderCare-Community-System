package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.*;
import com.example.oldcaresys.service.AdminAppointmentPackageService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/** 管理端体检套餐 CRUD 接口。 */
@Validated @RestController @RequestMapping("/api/admin/appointment-packages")
public class AdminAppointmentPackageApi {
    private final AdminAppointmentPackageService service;public AdminAppointmentPackageApi(AdminAppointmentPackageService s){service=s;}
    @GetMapping public JsonResult<PageInfo<AppointmentPackageDTO>> list(@RequestParam(required=false) String keyword,@RequestParam(required=false) String status,
            @RequestParam(defaultValue="1") @Min(1) int pageNum,@RequestParam(defaultValue="10") @Min(1) @Max(100) int pageSize){return JsonResult.ok(service.list(keyword,status,pageNum,pageSize,AudienceUtils.get()));}
    @GetMapping("/{id}") public JsonResult<AppointmentPackageDTO> detail(@PathVariable Long id){return JsonResult.ok(service.detail(id,AudienceUtils.get()));}
    @OperationLog(value="创建体检套餐",logResult=true) @PostMapping public JsonResult<AppointmentPackageDTO> create(@Valid @RequestBody AdminAppointmentPackageSaveDTO dto){return JsonResult.ok(service.create(dto,AudienceUtils.get()));}
    @OperationLog(value="修改体检套餐",targetIdEl="#id") @PutMapping("/{id}") public JsonResult<AppointmentPackageDTO> update(@PathVariable Long id,@Valid @RequestBody AdminAppointmentPackageSaveDTO dto){return JsonResult.ok(service.update(id,dto,AudienceUtils.get()));}
    @OperationLog(value="修改体检套餐状态",targetIdEl="#id") @PatchMapping("/{id}/status") public JsonResult<AppointmentPackageDTO> status(@PathVariable Long id,@Valid @RequestBody AdminPackageStatusDTO dto){return JsonResult.ok(service.updateStatus(id,dto.status(),AudienceUtils.get()));}
    @OperationLog(value="删除体检套餐",targetIdEl="#id") @DeleteMapping("/{id}") public JsonResult<Boolean> delete(@PathVariable Long id){return JsonResult.ok(service.delete(id,AudienceUtils.get()));}
}
