package com.meetingtaskpanner_backend.service;

import com.meetingtaskpanner_backend.entity.*;
import com.meetingtaskpanner_backend.entity.TaskStatus;
import com.meetingtaskpanner_backend.exception.MeetingValidationException;
import com.meetingtaskpanner_backend.repository.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.util.Units;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final MeetingRepository meetingRepository;
    private final AttendanceRepository attendanceRepository;
    private final MeetingNoteRepository meetingNoteRepository;
    private final TaskRepository taskRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final TaskAssignedUserRepository taskAssignedUserRepository;
    private final MeetingParticipantRepository meetingParticipantRepository;

    public ReportService(MeetingRepository meetingRepository, 
                         AttendanceRepository attendanceRepository,
                         MeetingNoteRepository meetingNoteRepository,
                         TaskRepository taskRepository,
                         EmployeeRepository employeeRepository,
                         UserRepository userRepository,
                         TaskAssignedUserRepository taskAssignedUserRepository,
                         MeetingParticipantRepository meetingParticipantRepository) {
        this.meetingRepository = meetingRepository;
        this.attendanceRepository = attendanceRepository;
        this.meetingNoteRepository = meetingNoteRepository;
        this.taskRepository = taskRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.taskAssignedUserRepository = taskAssignedUserRepository;
        this.meetingParticipantRepository = meetingParticipantRepository;
    }

    public byte[] generatePdfReport(Long meetingId) throws IOException {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new RuntimeException("Meeting not found with id: " + meetingId));
        validateReportReadiness(meeting, meetingId);

        List<Attendance> attendances = attendanceRepository.findByMeetingId(meetingId);
        List<MeetingNote> notes = meetingNoteRepository.findByMeetingId(meetingId);
        List<Task> tasks = taskRepository.findByMeetingId(meetingId);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            com.lowagie.text.Document document = new com.lowagie.text.Document(PageSize.A4, 42, 42, 48, 42);
            PdfWriter.getInstance(document, out);

            document.open();
            document.addTitle("MoM_" + meetingId);
            document.addAuthor("Meeting and Task Planner System");
            document.addCreationDate();
            addOfficeBranding(document);

            int totalParticipants = attendances.size();
            int presentCount = (int) attendances.stream().filter(Attendance::isPresent).count();
            int absentCount = totalParticipants - presentCount;

            Color brand = new Color(21, 54, 108);
            Color brandDeep = new Color(12, 32, 67);
            Color brandSoft = new Color(239, 244, 252);
            Color surface = new Color(248, 250, 252);
            Color surfaceAlt = new Color(243, 247, 252);
            Color border = new Color(203, 213, 225);
            Color textPrimary = new Color(15, 23, 42);
            Color textSecondary = new Color(71, 85, 105);
            Color textMuted = new Color(100, 116, 139);
            Color success = new Color(22, 101, 52);
            Color successSoft = new Color(220, 252, 231);
            Color danger = new Color(185, 28, 28);
            Color dangerSoft = new Color(254, 226, 226);
            Color warning = new Color(180, 83, 9);
            Color warningSoft = new Color(255, 237, 213);
            Color info = new Color(30, 64, 175);
            Color infoSoft = new Color(219, 234, 254);
            Color neutralSoft = new Color(226, 232, 240);

            Font eyebrowFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, new Color(191, 219, 254));
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 21, Color.WHITE);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(226, 232, 240));
            Font headerMetaLabelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, new Color(191, 219, 254));
            Font headerMetaValueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, brand);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, textMuted);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, textPrimary);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 11, textPrimary);
            Font bodyMutedFont = FontFactory.getFont(FontFactory.HELVETICA, 10, textSecondary);
            Font cardTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, brandDeep);
            Font metricLabelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, textMuted);
            Font metricValueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, brandDeep);
            Font tableHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
            Font tableCellFont = FontFactory.getFont(FontFactory.HELVETICA, 10, textPrimary);
            Font tableCellMutedFont = FontFactory.getFont(FontFactory.HELVETICA, 9, textSecondary);
            Font indexFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, textMuted);
            Font footerFont = FontFactory.getFont(FontFactory.HELVETICA, 9, textMuted);
            Font presentFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, success);
            Font absentFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, danger);
            Font inProgressFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, info);
            Font pendingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, warning);
            Font closedFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, textSecondary);

            String organizerName = meeting.getUserId() != null
                    ? userRepository.findById(meeting.getUserId()).map(User::getName).orElse("N/A")
                    : "N/A";

            PdfPTable heroTable = new PdfPTable(1);
            heroTable.setWidthPercentage(100);
            heroTable.setSpacingAfter(14f);

            PdfPCell heroCell = createContainerCell(brandDeep, brandDeep, 18f);

            Paragraph eyebrow = new Paragraph("OFFICIAL MINUTES OF MEETING", eyebrowFont);
            eyebrow.setSpacingAfter(6f);
            heroCell.addElement(eyebrow);

            Paragraph title = new Paragraph(safeText(meeting.getTitle(), "Untitled Meeting"), titleFont);
            title.setSpacingAfter(4f);
            heroCell.addElement(title);

            Paragraph subtitle = new Paragraph("Prepared by Meeting and Task Planner System", subtitleFont);
            subtitle.setSpacingAfter(12f);
            heroCell.addElement(subtitle);

            PdfPTable heroMetaTable = new PdfPTable(new float[]{1f, 1f, 1f});
            heroMetaTable.setWidthPercentage(100);
            heroMetaTable.addCell(createInfoCard("Department", safeText(meeting.getDepartmentName(), "N/A"), headerMetaLabelFont, headerMetaValueFont, brand, brand));
            heroMetaTable.addCell(createInfoCard("Organizer", organizerName, headerMetaLabelFont, headerMetaValueFont, brand, brand));
            heroMetaTable.addCell(createInfoCard("Status", formatStatus(meeting.getStatus()), headerMetaLabelFont, headerMetaValueFont, brand, brand));
            heroCell.addElement(heroMetaTable);

            heroTable.addCell(heroCell);
            document.add(heroTable);

            PdfPTable metricsTable = new PdfPTable(4);
            metricsTable.setWidthPercentage(100);
            metricsTable.setSpacingAfter(14f);
            metricsTable.setWidths(new float[]{1f, 1f, 1f, 1f});
            metricsTable.addCell(createMetricCard("Meeting Date", formatDate(meeting.getMeetingDate()), metricLabelFont, metricValueFont, brandSoft, border));
            metricsTable.addCell(createMetricCard("Meeting Time", formatTime(meeting.getStartTime()), metricLabelFont, metricValueFont, Color.WHITE, border));
            metricsTable.addCell(createMetricCard("Attendance", presentCount + "/" + totalParticipants, metricLabelFont, metricValueFont, brandSoft, border));
            metricsTable.addCell(createMetricCard("Action Items", String.valueOf(tasks.size()), metricLabelFont, metricValueFont, Color.WHITE, border));
            document.add(metricsTable);

            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(100);
            summaryTable.setSpacingAfter(14f);
            summaryTable.setWidths(new float[]{1f, 1f});
            summaryTable.addCell(createInfoCard("Meeting Date", formatDate(meeting.getMeetingDate()), labelFont, valueFont, brandSoft, border));
            summaryTable.addCell(createInfoCard("Meeting Time", formatTime(meeting.getStartTime()), labelFont, valueFont, Color.WHITE, border));
            summaryTable.addCell(createInfoCard("Department", safeText(meeting.getDepartmentName(), "N/A"), labelFont, valueFont, Color.WHITE, border));
            summaryTable.addCell(createInfoCard("Organizer", organizerName, labelFont, valueFont, brandSoft, border));
            summaryTable.addCell(createInfoCard("Status", formatStatus(meeting.getStatus()), labelFont, valueFont, brandSoft, border));
            summaryTable.addCell(createInfoCard("Notes Recorded", String.valueOf(notes.size()), labelFont, valueFont, Color.WHITE, border));
            document.add(summaryTable);

            addSectionHeading(document, "Agenda", sectionFont, brand);
            document.add(createContentBox(
                    safeText(meeting.getAgenda(), "No agenda provided."),
                    bodyFont,
                    surface,
                    border,
                    12f
            ));

            addSectionHeading(document, "Attendance Register", sectionFont, brand);
            if (attendances.isEmpty()) {
                document.add(createContentBox("No attendance records found.", bodyMutedFont, surface, border, 12f));
            } else {
                PdfPTable attendanceSummary = new PdfPTable(3);
                attendanceSummary.setWidthPercentage(100);
                attendanceSummary.setSpacingAfter(10f);
                attendanceSummary.setWidths(new float[]{1f, 1f, 1f});
                attendanceSummary.addCell(createMetricCard("Present", String.valueOf(presentCount), metricLabelFont, metricValueFont, successSoft, border));
                attendanceSummary.addCell(createMetricCard("Absent", String.valueOf(absentCount), metricLabelFont, metricValueFont, dangerSoft, border));
                attendanceSummary.addCell(createMetricCard("Total Participants", String.valueOf(totalParticipants), metricLabelFont, metricValueFont, surfaceAlt, border));
                document.add(attendanceSummary);

                PdfPTable attendanceTable = new PdfPTable(new float[]{0.65f, 2.45f, 1.2f, 1.3f});
                attendanceTable.setWidthPercentage(100);
                attendanceTable.setSpacingAfter(10f);
                attendanceTable.setWidths(new float[]{0.65f, 2.45f, 1.2f, 1.3f});
                attendanceTable.addCell(createTableHeaderCell("#", tableHeaderFont, brand));
                attendanceTable.addCell(createTableHeaderCell("Participant", tableHeaderFont, brand));
                attendanceTable.addCell(createTableHeaderCell("Status", tableHeaderFont, brand));
                attendanceTable.addCell(createTableHeaderCell("Arrival", tableHeaderFont, brand));

                for (int index = 0; index < attendances.size(); index++) {
                    Attendance attendance = attendances.get(index);
                    String userName = userRepository.findById(attendance.getUserId()).map(User::getName).orElse("Deleted User");
                    Color rowColor = index % 2 == 0 ? Color.WHITE : surfaceAlt;

                    attendanceTable.addCell(createTableBodyCell(String.valueOf(index + 1), indexFont, rowColor, border, Element.ALIGN_CENTER));
                    attendanceTable.addCell(createTableBodyCell(userName, tableCellFont, rowColor, border, Element.ALIGN_LEFT));
                    attendanceTable.addCell(createStatusCell(
                            attendance.isPresent() ? "Present" : "Absent",
                            attendance.isPresent() ? presentFont : absentFont,
                            attendance.isPresent() ? successSoft : dangerSoft,
                            border
                    ));
                    attendanceTable.addCell(createTableBodyCell(
                            safeText(attendance.getArrivalTime(), "--"),
                            tableCellFont,
                            rowColor,
                            border,
                            Element.ALIGN_CENTER
                    ));
                }

                document.add(attendanceTable);
            }

            addSectionHeading(document, "Decisions & Notes", sectionFont, brand);
            if (notes.isEmpty()) {
                document.add(createContentBox("No notes recorded.", bodyMutedFont, surface, border, 12f));
            } else {
                for (int index = 0; index < notes.size(); index++) {
                    MeetingNote note = notes.get(index);
                    PdfPTable noteCard = new PdfPTable(1);
                    noteCard.setWidthPercentage(100);
                    noteCard.setSpacingAfter(10f);

                    PdfPCell noteCell = createContainerCell(index % 2 == 0 ? new Color(250, 251, 255) : Color.WHITE, border, 12f);

                    Paragraph noteEyebrow = new Paragraph(String.format("NOTE %02d", index + 1), labelFont);
                    noteEyebrow.setSpacingAfter(4f);
                    noteCell.addElement(noteEyebrow);

                    Paragraph noteTitle = new Paragraph(safeText(note.getTitle(), "Untitled Note"), cardTitleFont);
                    noteTitle.setSpacingAfter(5f);
                    noteCell.addElement(noteTitle);

                    String noteMeta = "Department: " + safeText(note.getDepartment(), safeText(meeting.getDepartmentName(), "N/A"));
                    if (note.getTaskId() != null) {
                        noteMeta += " | Linked Task #" + note.getTaskId();
                    }
                    Paragraph metaParagraph = new Paragraph(noteMeta, bodyMutedFont);
                    metaParagraph.setSpacingAfter(8f);
                    noteCell.addElement(metaParagraph);

                    Paragraph noteBody = new Paragraph(safeText(note.getContent(), "No notes recorded."), bodyFont);
                    noteBody.setLeading(0f, 1.35f);
                    noteCell.addElement(noteBody);

                    noteCard.addCell(noteCell);
                    document.add(noteCard);
                }
            }

            addSectionHeading(document, "Action Items", sectionFont, brand);
            if (tasks.isEmpty()) {
                document.add(createContentBox("No action items assigned.", bodyMutedFont, surface, border, 12f));
            } else {
                PdfPTable taskTable = new PdfPTable(new float[]{0.55f, 3.05f, 2.15f, 1.2f, 1.15f});
                taskTable.setWidthPercentage(100);
                taskTable.setSpacingAfter(10f);
                taskTable.setWidths(new float[]{0.55f, 3.05f, 2.15f, 1.2f, 1.15f});
                taskTable.addCell(createTableHeaderCell("#", tableHeaderFont, brand));
                taskTable.addCell(createTableHeaderCell("Action Item", tableHeaderFont, brand));
                taskTable.addCell(createTableHeaderCell("Assigned To", tableHeaderFont, brand));
                taskTable.addCell(createTableHeaderCell("Deadline", tableHeaderFont, brand));
                taskTable.addCell(createTableHeaderCell("Status", tableHeaderFont, brand));

                for (int index = 0; index < tasks.size(); index++) {
                    Task task = tasks.get(index);
                    Color rowColor = index % 2 == 0 ? Color.WHITE : surfaceAlt;

                    taskTable.addCell(createTableBodyCell(String.valueOf(index + 1), indexFont, rowColor, border, Element.ALIGN_CENTER));

                    PdfPCell taskCell = createContainerCell(rowColor, border, 10f);

                    Paragraph taskTitle = new Paragraph(safeText(task.getTitle(), "Untitled Task"), cardTitleFont);
                    taskTitle.setSpacingAfter(4f);
                    taskCell.addElement(taskTitle);

                    if (task.getDescription() != null && !task.getDescription().isBlank()
                            && !task.getDescription().equals(task.getTitle())) {
                        Paragraph taskDescription = new Paragraph(task.getDescription(), tableCellMutedFont);
                        taskDescription.setLeading(0f, 1.3f);
                        taskCell.addElement(taskDescription);
                    }
                    taskTable.addCell(taskCell);

                    taskTable.addCell(createTableBodyCell(
                            getAssignedUserNames(task.getId()),
                            tableCellFont,
                            rowColor,
                            border,
                            Element.ALIGN_LEFT
                    ));
                    taskTable.addCell(createTableBodyCell(
                            formatDate(task.getDeadline()),
                            tableCellFont,
                            rowColor,
                            border,
                            Element.ALIGN_CENTER
                    ));
                    taskTable.addCell(createStatusCell(
                            formatStatus(task.getStatus()),
                            resolveStatusFont(task.getStatus(), presentFont, inProgressFont, pendingFont, absentFont, closedFont),
                            resolveStatusBackground(task.getStatus(), successSoft, infoSoft, warningSoft, dangerSoft, neutralSoft),
                            border
                    ));
                }
                document.add(taskTable);
            }

            PdfPTable footerTable = new PdfPTable(1);
            footerTable.setWidthPercentage(100);
            footerTable.setSpacingBefore(6f);

            PdfPCell footerCell = createContainerCell(surface, border, 10f);
            Paragraph footer = new Paragraph(
                    "Generated on " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                            + " by Meeting and Task Planner System for official review.",
                    footerFont
            );
            footer.setAlignment(Element.ALIGN_RIGHT);
            footerCell.addElement(footer);
            footerTable.addCell(footerCell);
            document.add(footerTable);

            document.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new IOException("Failed to generate PDF report", e);
        }
    }

    public byte[] generateDocxReport(Long meetingId) throws IOException {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() -> new RuntimeException("Meeting not found with id: " + meetingId));
        validateReportReadiness(meeting, meetingId);

        List<Attendance> attendances = attendanceRepository.findByMeetingId(meetingId);
        List<MeetingNote> notes = meetingNoteRepository.findByMeetingId(meetingId);
        List<Task> tasks = taskRepository.findByMeetingId(meetingId);

        try (XWPFDocument document = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            addOfficeBranding(document);

            XWPFParagraph title = document.createParagraph();
            title.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = title.createRun();
            titleRun.setBold(true);
            titleRun.setFontSize(18);
            titleRun.setText("Minutes of Meeting: " + (meeting.getTitle() != null ? meeting.getTitle() : "Untitled"));

            String dateStr = meeting.getMeetingDate() != null ? meeting.getMeetingDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy")) : "N/A";
            addTextLine(document, "Date: " + dateStr);
            addTextLine(document, "Time: " + (meeting.getStartTime() != null ? meeting.getStartTime().toString() : "N/A"));
            addTextLine(document, "Department: " + (meeting.getDepartmentName() != null ? meeting.getDepartmentName() : "N/A"));

            addHeading(document, "\nAgenda:");
            addTextLine(document, meeting.getAgenda() != null ? meeting.getAgenda() : "No agenda provided.");

            addHeading(document, "\nAttendance:");
            if (attendances.isEmpty()) {
                addTextLine(document, "No attendance records found.");
            } else {
                for (Attendance att : attendances) {
                    String userName = userRepository.findById(att.getUserId()).map(User::getName).orElse("Deleted User");
                    addTextLine(document, "- " + userName + " [" + (att.isPresent() ? "PRESENT" : "ABSENT") + "]");
                }
            }

            addHeading(document, "\nDecisions & Notes:");
            if (notes.isEmpty()) {
                addTextLine(document, "No notes recorded.");
            } else {
                for (MeetingNote note : notes) {
                    XWPFParagraph noteTitlePara = document.createParagraph();
                    XWPFRun rTitle = noteTitlePara.createRun();
                    rTitle.setBold(true);
                    rTitle.setText(note.getTitle() != null ? note.getTitle() : "Untitled Note");
                    
                    XWPFParagraph noteContentPara = document.createParagraph();
                    XWPFRun rContent = noteContentPara.createRun();
                    rContent.setText(note.getContent() != null ? note.getContent() : "");
                }
            }

            addHeading(document, "\nAction Items:");
            if (!tasks.isEmpty()) {
                XWPFTable table = document.createTable();
                XWPFTableRow header = table.getRow(0);
                header.getCell(0).setText("Task");
                header.addNewTableCell().setText("Assigned To");
                header.addNewTableCell().setText("Deadline");

                for (Task task : tasks) {
                    XWPFTableRow row = table.createRow();
                    row.getCell(0).setText(task.getDescription() != null ? task.getDescription() : "");
                    row.getCell(1).setText(getAssignedUserNames(task.getId()));
                    row.getCell(2).setText(task.getDeadline() != null ? task.getDeadline().toString() : "N/A");
                }
            } else {
                addTextLine(document, "No action items assigned.");
            }

            document.write(out);
            return out.toByteArray();
        }
    }

    private void validateReportReadiness(Meeting meeting, Long meetingId) {
        if (meeting.getStatus() != MeetingStatus.COMPLETED) {
            throw new MeetingValidationException("MoM can be downloaded only after the meeting is finalized.");
        }

        List<MeetingParticipant> participants = meetingParticipantRepository.findByMeetingId(meetingId);
        List<Attendance> attendances = attendanceRepository.findByMeetingId(meetingId);
        if (!participants.isEmpty() && attendances.size() < participants.size()) {
            throw new MeetingValidationException("Mark attendance for all participants before downloading the MoM.");
        }

        List<MeetingNote> notes = meetingNoteRepository.findByMeetingId(meetingId);
        if (notes.isEmpty()) {
            throw new MeetingValidationException("Add meeting notes before downloading the MoM.");
        }

        List<Task> tasks = taskRepository.findByMeetingId(meetingId);
        if (tasks.isEmpty()) {
            throw new MeetingValidationException("Assign tasks to employees before downloading the MoM.");
        }

        boolean allTasksAssigned = tasks.stream()
                .allMatch(task -> !taskAssignedUserRepository.findByTaskId(task.getId()).isEmpty());
        if (!allTasksAssigned) {
            throw new MeetingValidationException("Assign at least one employee to every task before downloading the MoM.");
        }
    }

    private void addSectionHeading(com.lowagie.text.Document document, String title, Font font, Color accentColor) throws DocumentException {
        PdfPTable sectionTable = new PdfPTable(new float[]{0.18f, 3.82f});
        sectionTable.setWidthPercentage(100);
        sectionTable.setSpacingBefore(6f);
        sectionTable.setSpacingAfter(8f);

        PdfPCell accentCell = new PdfPCell();
        accentCell.setBackgroundColor(accentColor);
        accentCell.setBorder(Rectangle.NO_BORDER);
        accentCell.setFixedHeight(24f);
        sectionTable.addCell(accentCell);

        PdfPCell sectionCell = new PdfPCell(new Phrase(title, font));
        sectionCell.setBorder(Rectangle.NO_BORDER);
        sectionCell.setPaddingLeft(10f);
        sectionCell.setPaddingTop(6f);
        sectionCell.setPaddingBottom(6f);
        sectionCell.setBackgroundColor(new Color(245, 247, 250));
        sectionTable.addCell(sectionCell);

        document.add(sectionTable);
    }

    private PdfPCell createInfoCard(String label, String value, Font labelFont, Font valueFont, Color backgroundColor, Color borderColor) {
        PdfPCell labelCell = createContainerCell(backgroundColor, borderColor, 8f);
        Paragraph labelParagraph = new Paragraph(label, labelFont);
        labelParagraph.setSpacingAfter(4f);
        labelCell.addElement(labelParagraph);

        Paragraph valueParagraph = new Paragraph(value, valueFont);
        valueParagraph.setLeading(0f, 1.2f);
        labelCell.addElement(valueParagraph);
        return labelCell;
    }

    private PdfPCell createMetricCard(String label, String value, Font labelFont, Font valueFont, Color backgroundColor, Color borderColor) {
        PdfPCell metricCell = createContainerCell(backgroundColor, borderColor, 10f);
        Paragraph labelParagraph = new Paragraph(label, labelFont);
        labelParagraph.setSpacingAfter(6f);
        metricCell.addElement(labelParagraph);

        Paragraph valueParagraph = new Paragraph(value, valueFont);
        metricCell.addElement(valueParagraph);
        return metricCell;
    }

    private PdfPTable createContentBox(String text, Font font, Color backgroundColor, Color borderColor, float padding) {
        PdfPTable wrapper = new PdfPTable(1);
        wrapper.setWidthPercentage(100);
        wrapper.setSpacingAfter(10f);

        PdfPCell cell = createContainerCell(backgroundColor, borderColor, padding);
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setLeading(0f, 1.35f);
        cell.addElement(paragraph);
        wrapper.addCell(cell);
        return wrapper;
    }

    private PdfPCell createTableHeaderCell(String text, Font font, Color backgroundColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(backgroundColor);
        cell.setBorderColor(backgroundColor);
        cell.setPadding(8f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return cell;
    }

    private PdfPCell createStatusCell(String text, Font font, Color backgroundColor, Color borderColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(backgroundColor);
        cell.setBorderColor(borderColor);
        cell.setPadding(8f);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return cell;
    }

    private PdfPCell createTableBodyCell(String text, Font font, Color backgroundColor, Color borderColor, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(backgroundColor);
        cell.setBorderColor(borderColor);
        cell.setPadding(8f);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return cell;
    }

    private PdfPCell createContainerCell(Color backgroundColor, Color borderColor, float padding) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(backgroundColor);
        cell.setBorderColor(borderColor);
        cell.setPadding(padding);
        cell.setVerticalAlignment(Element.ALIGN_TOP);
        return cell;
    }

    private Font resolveStatusFont(TaskStatus status, Font completedFont, Font inProgressFont, Font pendingFont, Font overdueFont, Font closedFont) {
        if (status == null) {
            return closedFont;
        }
        switch (status) {
            case COMPLETED:
                return completedFont;
            case IN_PROGRESS:
                return inProgressFont;
            case PENDING:
                return pendingFont;
            case OVERDUE:
                return overdueFont;
            case CLOSED:
            default:
                return closedFont;
        }
    }

    private Color resolveStatusBackground(TaskStatus status, Color completedColor, Color inProgressColor, Color pendingColor, Color overdueColor, Color closedColor) {
        if (status == null) {
            return closedColor;
        }
        switch (status) {
            case COMPLETED:
                return completedColor;
            case IN_PROGRESS:
                return inProgressColor;
            case PENDING:
                return pendingColor;
            case OVERDUE:
                return overdueColor;
            case CLOSED:
            default:
                return closedColor;
        }
    }

    private String formatDate(LocalDate date) {
        return date != null ? date.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")) : "N/A";
    }

    private String formatTime(java.time.LocalTime time) {
        return time != null ? time.format(DateTimeFormatter.ofPattern("HH:mm")) : "N/A";
    }

    private String formatStatus(Enum<?> status) {
        if (status == null) {
            return "N/A";
        }

        String[] words = status.name().toLowerCase().split("_");
        StringBuilder builder = new StringBuilder();
        for (String word : words) {
            if (word.isBlank()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(word.charAt(0)));
            builder.append(word.substring(1));
        }
        return builder.toString();
    }

    private String safeText(String value, String fallback) {
        return value != null && !value.isBlank() ? value : fallback;
    }

    private void addOfficeBranding(com.lowagie.text.Document document) throws IOException, DocumentException {
        byte[] brandingBytes = loadOfficeBranding();
        if (brandingBytes.length == 0) {
            return;
        }

        Image brandingImage = Image.getInstance(brandingBytes);
        brandingImage.scaleToFit(320f, 64f);
        brandingImage.setAlignment(Element.ALIGN_CENTER);
        document.add(brandingImage);

        Paragraph spacer = new Paragraph(" ");
        spacer.setSpacingAfter(4f);
        document.add(spacer);
    }

    private void addOfficeBranding(XWPFDocument document) throws IOException {
        byte[] brandingBytes = loadOfficeBranding();
        if (brandingBytes.length == 0) {
            return;
        }

        XWPFParagraph brandingParagraph = document.createParagraph();
        brandingParagraph.setAlignment(ParagraphAlignment.CENTER);
        brandingParagraph.setSpacingAfter(120);

        XWPFRun brandingRun = brandingParagraph.createRun();
        try (ByteArrayInputStream logoStream = new ByteArrayInputStream(brandingBytes)) {
            brandingRun.addPicture(
                    logoStream,
                    org.apache.poi.xwpf.usermodel.Document.PICTURE_TYPE_PNG,
                    "office-header.png",
                    Units.toEMU(320),
                    Units.toEMU(64)
            );
        } catch (Exception e) {
            throw new IOException("Failed to embed office branding in DOCX report", e);
        }
    }

    private byte[] loadOfficeBranding() throws IOException {
        ClassPathResource brandingResource = new ClassPathResource("branding/office-header.png");
        if (!brandingResource.exists()) {
            return new byte[0];
        }

        try (InputStream inputStream = brandingResource.getInputStream()) {
            return inputStream.readAllBytes();
        }
    }

    private void addTextLine(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        XWPFRun run = paragraph.createRun();
        run.setText(text);
    }

    private void addHeading(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        XWPFRun run = paragraph.createRun();
        run.setBold(true);
        run.setFontSize(14);
        run.setText(text);
    }

    public byte[] generateGlobalReport(String reportId, String format) throws IOException {
        if (!"pdf".equalsIgnoreCase(format) && !"xlsx".equalsIgnoreCase(format)) {
            throw new IllegalArgumentException("Unsupported report format. Use pdf or xlsx.");
        }

        boolean isPdf = "pdf".equalsIgnoreCase(format);
        switch (reportId) {
            case "team-performance":
                return generateTeamPerformanceReport(isPdf);
            case "dept-accountability":
                return generateTaskStatusReport(isPdf);
            case "meeting-attendance":
                return generateAttendanceAuditReport(isPdf);
            case "overdue-task-audit":
                return generateOverdueAuditReport(isPdf);
            case "all-meeting-minutes":
                return generateMeetingRegistryReport(isPdf);
            default:
                throw new IllegalArgumentException("Unknown report id: " + reportId);
        }
    }

    private byte[] generateMeetingRegistryReport(boolean isPdf) throws IOException {
        List<Meeting> meetings = meetingRepository.findAll();
        List<Object[]> data = meetings.stream().map(m -> {
            String organizerName = "N/A";
            if (m.getUserId() != null) {
                organizerName = userRepository.findById(m.getUserId())
                        .map(User::getName)
                        .orElse("N/A");
            }
            return new Object[]{
                m.getId().toString(),
                m.getTitle() != null ? m.getTitle() : "Untitled",
                m.getMeetingDate() != null ? m.getMeetingDate().toString() : "N/A",
                m.getDepartmentName() != null ? m.getDepartmentName() : "N/A",
                m.getStatus() != null ? m.getStatus().toString() : "N/A",
                organizerName
            };
        }).collect(Collectors.toList());
        
        String title = "Complete Meeting Minutes Registry";
        String[] headers = {"ID", "Title", "Date", "Department", "Status", "Organizer"};
        
        if (isPdf) {
            return generateGenericPdf(title, headers, data);
        } else {
            return generateGenericExcel(title, headers, data);
        }
    }

    private byte[] generateTeamPerformanceReport(boolean isPdf) throws IOException {
        List<Object[]> rawPerformance = taskRepository.findTeamPerformanceRaw();

        List<Object[]> data = rawPerformance.stream().map(row -> {
            String teamName = (String) row[0];
            long total = ((Number) row[1]).longValue();
            long completed = ((Number) row[2]).longValue();
            double completionPercentage = total == 0
                    ? 0
                    : (double) completed / total * 100;

            return new Object[]{
                    teamName != null ? teamName : "N/A",
                    total,
                    completed,
                    String.format("%.2f%%", completionPercentage)
            };
        }).collect(Collectors.toList());

        String title = "Team Performance Report";
        String[] headers = {"Team", "Total Tasks", "Completed Tasks", "Completion %"};

        if (isPdf) {
            return generateGenericPdf(title, headers, data);
        } else {
            return generateGenericExcel(title, headers, data);
        }
    }

    private byte[] generateTaskStatusReport(boolean isPdf) throws IOException {
        List<Task> tasks = taskRepository.findAll();
        List<Object[]> data = tasks.stream().map(t -> new Object[]{
            t.getId().toString(),
            getAssignedUserNames(t.getId()),
            t.getDepartment() != null ? t.getDepartment() : "N/A",
            t.getStatus() != null ? t.getStatus().toString() : "N/A",
            t.getDeadline() != null ? t.getDeadline().toString() : "N/A"
        }).collect(Collectors.toList());
        
        String title = "Global Task Status Report";
        String[] headers = {"ID", "Owner", "Department", "Status", "Deadline"};
        
        if (isPdf) {
            return generateGenericPdf(title, headers, data);
        } else {
            return generateGenericExcel(title, headers, data);
        }
    }

    private byte[] generateAttendanceAuditReport(boolean isPdf) throws IOException {
        List<Attendance> attendances = attendanceRepository.findAll();
        List<Object[]> data = attendances.stream().map(a -> {
            String userName = "Deleted User";
            String dept = "N/A";
            User user = userRepository.findById(a.getUserId()).orElse(null);
            if (user != null) {
                userName = user.getName() != null ? user.getName() : "Anonymous";
                dept = employeeRepository.findByUserId(user.getId())
                        .map(Employee::getDepartmentName)
                        .orElse("N/A");
            }

            Meeting meeting = meetingRepository.findById(a.getMeetingId()).orElse(null);
            String meetingTitle = meeting != null && meeting.getTitle() != null ? meeting.getTitle() : "N/A (Meeting Deleted)";

            return new Object[]{
                meetingTitle,
                userName,
                dept != null ? dept : "N/A",
                a.isPresent() ? "PRESENT" : "ABSENT",
                a.getArrivalTime() != null ? a.getArrivalTime() : "N/A"
            };
        }).collect(Collectors.toList());
        
        String title = "Global Attendance Audit Report";
        String[] headers = {"Meeting", "Employee", "Department", "Status", "Arrival"};
        
        if (isPdf) {
            return generateGenericPdf(title, headers, data);
        } else {
            return generateGenericExcel(title, headers, data);
        }
    }

    private byte[] generateOverdueAuditReport(boolean isPdf) throws IOException {
        List<Task> overdueTasks = taskRepository.findAll().stream()
                .filter(t -> t.getDeadline() != null
                        && t.getDeadline().isBefore(LocalDate.now())
                        && t.getStatus() != TaskStatus.COMPLETED
                        && t.getStatus() != TaskStatus.CLOSED)
                .collect(Collectors.toList());
                
        List<Object[]> data = overdueTasks.stream().map(t -> new Object[]{
            t.getId().toString(),
            t.getDescription() != null ? t.getDescription() : "",
            getAssignedUserNames(t.getId()),
            t.getDeadline() != null ? t.getDeadline().toString() : "N/A"
        }).collect(Collectors.toList());
        
        String title = "Overdue Task Audit Report";
        String[] headers = {"ID", "Task Description", "Owner", "Deadline"};
        
        if (isPdf) {
            return generateGenericPdf(title, headers, data);
        } else {
            return generateGenericExcel(title, headers, data);
        }
    }

    private String getAssignedUserNames(Long taskId) {
        if (taskId == null) return "Unassigned";
        List<TaskAssignedUser> assignments = taskAssignedUserRepository.findByTaskId(taskId);
        if (assignments.isEmpty()) return "Unassigned";
        
        List<Long> userIds = assignments.stream().map(TaskAssignedUser::getUserId).collect(Collectors.toList());
        return userRepository.findAllById(userIds).stream()
                .map(u -> u.getName() != null ? u.getName() : "Anonymous")
                .collect(Collectors.joining(", "));
    }

    private byte[] generateGenericPdf(String titleText, String[] headers, List<Object[]> data) throws IOException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            com.lowagie.text.Document document = new com.lowagie.text.Document();
            PdfWriter.getInstance(document, out);
            document.open();
            
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 10);

            Paragraph title = new Paragraph(titleText != null ? titleText : "", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

            PdfPTable table = new PdfPTable(headers.length);
            table.setWidthPercentage(100);
            
            for (String header : headers) {
                table.addCell(new Paragraph(header != null ? header : "", headerFont));
            }
            
            for (Object[] row : data) {
                for (Object cell : row) {
                    table.addCell(new Paragraph(cell != null ? cell.toString() : "", cellFont));
                }
            }
            
            document.add(table);
            document.close();
            return out.toByteArray();
        }
    }

    private byte[] generateGenericExcel(String titleText, String[] headers, List<Object[]> data) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("Report");
            
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                headerRow.createCell(i).setCellValue(headers[i] != null ? headers[i] : "");
            }
            
            int rowIdx = 1;
            for (Object[] rowData : data) {
                Row row = sheet.createRow(rowIdx++);
                for (int i = 0; i < rowData.length; i++) {
                    row.createCell(i).setCellValue(rowData[i] != null ? rowData[i].toString() : "");
                }
            }
            
            workbook.write(out);
            return out.toByteArray();
        }
    }
}
