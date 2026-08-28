package com.example.oldcaresys.entity.DTO;

/** 积分变动结果；duplicate=true 表示幂等重试，没有再次变更余额。 */
public record PointsChangeResultDTO(Long ledgerId, Integer balanceAfter, boolean duplicate) {
}
