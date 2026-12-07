package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.Meeting;
import com.meetingtaskpanner_backend.entity.MeetingStatus;
import com.meetingtaskpanner_backend.repository.MeetingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

@Component
public class MeetingExpirationScheduler {

    private static final Logger logger = LoggerFactory.getLogger(MeetingExpirationScheduler.class);
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Kolkata");

    private final MeetingRepository meetingRepository;

    public MeetingExpirationScheduler(MeetingRepository meetingRepository) {
        this.meetingRepository = meetingRepository;
    }

    @Scheduled(initialDelayString = "PT30S", fixedDelayString = "PT5M")
    @Transactional
    public void cancelExpiredMeetings() {
        LocalDate today = LocalDate.now(ZONE_ID);
        LocalTime now = LocalTime.now(ZONE_ID);

        List<Meeting> expiredMeetings = meetingRepository.findExpiredMeetings(
                Arrays.asList(MeetingStatus.PLANNED, MeetingStatus.SCHEDULED),
                today,
                now
        );

        if (expiredMeetings.isEmpty()) {
            return;
        }

        expiredMeetings.forEach(meeting -> meeting.setStatus(MeetingStatus.CANCELLED));
        meetingRepository.saveAll(expiredMeetings);

        logger.info("Auto-cancelled {} expired meetings", expiredMeetings.size());
    }
}
