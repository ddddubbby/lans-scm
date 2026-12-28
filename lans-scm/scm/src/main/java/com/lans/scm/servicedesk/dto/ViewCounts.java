package com.lans.scm.servicedesk.dto;

public record ViewCounts(long mine, long all, long overdue, long transit, long closed) {
}
