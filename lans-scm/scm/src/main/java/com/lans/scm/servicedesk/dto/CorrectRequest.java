package com.lans.scm.servicedesk.dto;

import java.util.List;

/**
 * 追加更正,省略的标签和统计项不改
 */
public record CorrectRequest(Long id, Integer version, String content, List<String> images, Long tagId,
                             Boolean statQuality, Boolean statTraining, Boolean statCalibration,
                             Boolean statRepair) implements OrderCommand {
}
