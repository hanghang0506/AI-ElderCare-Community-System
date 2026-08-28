package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.DTO.MessageDTO;
import com.example.oldcaresys.entity.DTO.UnreadCountDTO;
import com.example.oldcaresys.service.MemberMessageService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 会员端站内消息接口。 */
@RestController
@RequestMapping("/api/member/messages")
public class MemberMessageApi {

    private final MemberMessageService messageService;

    public MemberMessageApi(MemberMessageService messageService) {
        this.messageService = messageService;
    }

    @GetMapping
    public JsonResult<PageInfo<MessageDTO>> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer isRead,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        return JsonResult.ok(messageService.list(
                AudienceUtils.get(), type, isRead, pageNum, pageSize));
    }

    @GetMapping("/{messageId}")
    public JsonResult<MessageDTO> detail(@PathVariable Long messageId) {
        return JsonResult.ok(messageService.detail(AudienceUtils.get(), messageId));
    }

    @PatchMapping("/{messageId}/read")
    public JsonResult<Boolean> markRead(@PathVariable Long messageId) {
        return JsonResult.ok(messageService.markRead(AudienceUtils.get(), messageId));
    }

    @PatchMapping("/read-all")
    public JsonResult<Integer> markAllRead() {
        return JsonResult.ok(messageService.markAllRead(AudienceUtils.get()));
    }

    @GetMapping("/unread-count")
    public JsonResult<UnreadCountDTO> unreadCount() {
        return JsonResult.ok(messageService.unreadCount(AudienceUtils.get()));
    }
}
