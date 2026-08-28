package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.FileAccessDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.service.AvatarFileService;
import com.example.oldcaresys.util.AudienceUtils;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 会员头像文件接口。 */
@RestController
@RequestMapping("/api/member/files")
public class MemberFileApi {

    private final AvatarFileService avatarFileService;

    public MemberFileApi(AvatarFileService avatarFileService) {
        this.avatarFileService = avatarFileService;
    }

    @OperationLog(value = "上传个人头像", logArgs = false, logResult = false)
    @PostMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public JsonResult<FileAccessDTO> uploadAvatar(@RequestParam("file") MultipartFile file) {
        User current = requiredCurrentUser();
        return JsonResult.ok(avatarFileService.upload(current.getId(), file));
    }

    @GetMapping("/avatar/{userId}")
    public JsonResult<FileAccessDTO> getAvatar(@PathVariable Long userId) {
        requiredCurrentUser();
        return JsonResult.ok(avatarFileService.getAccess(userId));
    }

    private User requiredCurrentUser() {
        User current = AudienceUtils.get();
        if (current == null || current.getId() == null) {
            throw new BizException("请先登录", 401);
        }
        return current;
    }
}
