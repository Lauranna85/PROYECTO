package com.club.archery.classschedule.application;

import com.club.archery.classschedule.api.dto.ClassSessionSummaryResponse;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BootstrapClassScheduleService implements ClassScheduleService {

    @Override
    public List<ClassSessionSummaryResponse> listSessions() {
        return List.of();
    }
}
