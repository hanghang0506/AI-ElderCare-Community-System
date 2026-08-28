package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.FileAccessDTO;
import com.example.oldcaresys.service.ReportFileService;
import com.example.oldcaresys.util.AudienceUtils;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 体检报告上传和受控下载接口。 */
@RestController
@RequestMapping("/api")
public class ReportFileApi {

    private final ReportFileService reportFileService;

    public ReportFileApi(ReportFileService reportFileService) {
        this.reportFileService = reportFileService;
    }

    @OperationLog(value = "上传体检报告", targetIdEl = "#appointmentId", logArgs = false, logResult = false)
    @PostMapping(value = "/admin/reports/{appointmentId}/file",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public JsonResult<FileAccessDTO> uploadReport(@PathVariable Long appointmentId,
                                                  @RequestParam("file") MultipartFile file) {
        return JsonResult.ok(reportFileService.upload(appointmentId, file, AudienceUtils.get()));
    }

    @OperationLog(value = "获取体检报告下载地址", targetIdEl = "#appointmentId", logResult = false)
    @GetMapping("/reports/{appointmentId}/download")
    public JsonResult<FileAccessDTO> downloadReport(@PathVariable Long appointmentId) {
        return JsonResult.ok(reportFileService.getDownloadAccess(appointmentId, AudienceUtils.get()));
    }
}
