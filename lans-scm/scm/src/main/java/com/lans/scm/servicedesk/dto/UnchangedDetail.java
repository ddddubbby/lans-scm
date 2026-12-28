package com.lans.scm.servicedesk.dto;

/**
 * updateInfo 没有任何改动时返回,不写记录、不加版本号
 */
public record UnchangedDetail(boolean unchanged, OrderDetail detail) {
}
