package com.club.archery.classschedule.application;

import com.club.archery.classschedule.api.dto.ClassSessionSummaryResponse;
import java.util.List;

public interface ClassScheduleService {

    List<ClassSessionSummaryResponse> listSessions();
}
