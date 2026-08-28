package com.example.oldcaresys.controller;

import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.ChangePasswordDTO;
import com.example.oldcaresys.entity.DTO.MemberProfileDTO;
import com.example.oldcaresys.entity.DTO.UpdateProfileDTO;
import com.example.oldcaresys.service.MemberProfileService;
import com.example.oldcaresys.util.AudienceUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 个人中心只使用 JWT 中的当前用户 ID，不接受客户端传 userId。 */
@RestController
@RequestMapping("/api/member/profile")
public class MemberProfileApi {

    private final MemberProfileService profileService;

    public MemberProfileApi(MemberProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public JsonResult<MemberProfileDTO> getProfile() {
        return JsonResult.ok(profileService.getProfile(AudienceUtils.get()));
    }

    @OperationLog(value = "修改个人资料", logArgs = false)
    @PutMapping
    public JsonResult<MemberProfileDTO> updateProfile(@Valid @RequestBody UpdateProfileDTO request) {
        return JsonResult.ok(profileService.updateProfile(request, AudienceUtils.get()));
    }

    @OperationLog(value = "修改本人密码", logArgs = false, logResult = false)
    @PutMapping("/password")
    public JsonResult<Boolean> changePassword(@Valid @RequestBody ChangePasswordDTO request) {
        profileService.changePassword(request, AudienceUtils.get());
        return JsonResult.ok(true);
    }
}
