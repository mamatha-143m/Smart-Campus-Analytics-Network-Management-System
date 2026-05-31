package com.smartcampus.analytics;

import com.smartcampus.model.AttendanceSummary;
import com.smartcampus.service.AttendanceService;
import com.smartcampus.service.NetworkService;
import com.smartcampus.service.StudentService;
import com.smartcampus.utils.AppLogger;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/**
 * ChartGenerator - creates JFreeChart charts for the analytics dashboard.
 * All charts use a consistent dark-blue-and-white color scheme.
 *
 * @author Smart Campus Team
 * @version 1.0
 */
public class ChartGenerator {

    private static final AppLogger logger = AppLogger.getInstance();

    // Brand colors
    private static final Color PRIMARY   = new Color(13,  71, 161);
    private static final Color ACCENT    = new Color(30, 136, 229);
    private static final Color SUCCESS   = new Color(46, 125,  50);
    private static final Color WARNING   = new Color(245, 124,   0);
    private static final Color DANGER    = new Color(198,  40,  40);
    private static final Color LIGHT_BG  = new Color(245, 248, 255);
    private static final Color GRID_LINE = new Color(220, 225, 235);

    private final AttendanceService attendanceService;
    private final StudentService    studentService;
    private final NetworkService    networkService;

    public ChartGenerator() {
        this.attendanceService = new AttendanceService();
        this.studentService    = new StudentService();
        this.networkService    = new NetworkService();
    }

    // ----------------------------------------------------------------
    // PIE CHARTS
    // ----------------------------------------------------------------

    /**
     * Pie chart: overall Present / Absent / Late distribution.
     */
    public JFreeChart createAttendancePieChart() {
        int[] counts = attendanceService.getOverallPresentAbsentCounts();

        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        dataset.setValue("Present", counts[0]);
        dataset.setValue("Absent",  counts[1]);
        dataset.setValue("Late",    counts[2]);

        JFreeChart chart = ChartFactory.createPieChart(
                "Overall Attendance Distribution", dataset, true, true, false);

        PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
        plot.setSectionPaint("Present", SUCCESS);
        plot.setSectionPaint("Absent",  DANGER);
        plot.setSectionPaint("Late",    WARNING);
        plot.setBackgroundPaint(LIGHT_BG);
        plot.setOutlinePaint(null);
        plot.setLabelFont(new Font("SansSerif", Font.PLAIN, 12));
        plot.setShadowPaint(null);

        styleChart(chart);
        return chart;
    }

    /**
     * Pie chart: student count per department.
     */
    public JFreeChart createStudentsByDeptPieChart() {
        List<Object[]> data = studentService.getStudentCountByDepartment();
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        for (Object[] row : data) {
            if ((int) row[1] > 0) dataset.setValue((String) row[0], (int) row[1]);
        }

        JFreeChart chart = ChartFactory.createPieChart(
                "Students by Department", dataset, true, true, false);

        Color[] colors = {PRIMARY, ACCENT, SUCCESS, WARNING, new Color(156, 39, 176)};
        PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
        plot.setBackgroundPaint(LIGHT_BG);
        plot.setOutlinePaint(null);
        plot.setShadowPaint(null);
        int i = 0;
        for (Object[] row : data) {
            if ((int) row[1] > 0)
                plot.setSectionPaint((String) row[0], colors[i++ % colors.length]);
        }

        styleChart(chart);
        return chart;
    }

    /**
     * Pie chart: network bandwidth by protocol.
     */
    public JFreeChart createNetworkProtocolPieChart() {
        List<Object[]> data = networkService.getBandwidthByProtocol();
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        for (Object[] row : data) dataset.setValue((String) row[0], (double) row[1]);

        JFreeChart chart = ChartFactory.createPieChart(
                "Bandwidth by Protocol (24h)", dataset, true, true, false);

        PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
        plot.setBackgroundPaint(LIGHT_BG);
        plot.setOutlinePaint(null);
        plot.setShadowPaint(null);

        styleChart(chart);
        return chart;
    }

    // ----------------------------------------------------------------
    // BAR CHARTS
    // ----------------------------------------------------------------

    /**
     * Bar chart: attendance % per student for a given subject.
     */
    public JFreeChart createAttendanceBarChart(int subjectId, String subjectName) {
        List<AttendanceSummary> summaries = attendanceService.getAttendanceSummaryBySubject(subjectId);
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (AttendanceSummary s : summaries) {
            dataset.addValue(s.getAttendancePercent(), "Attendance %", s.getStudentCode());
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "Attendance % - " + subjectName,
                "Student", "Attendance (%)",
                dataset, PlotOrientation.VERTICAL, false, true, false);

        styleBarChart(chart, dataset);

        // Colour bars by risk level
        CategoryPlot plot = chart.getCategoryPlot();
        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        for (int i = 0; i < summaries.size(); i++) {
            AttendanceSummary s = summaries.get(i);
            Color c = switch (s.getRiskLevel()) {
                case "CRITICAL" -> DANGER;
                case "WARNING"  -> WARNING;
                default         -> SUCCESS;
            };
            renderer.setSeriesPaint(0, ACCENT);
            // Individual bar colours
            renderer.setSeriesPaint(0, c);
        }
        // Add 75% threshold line
        plot.addRangeMarker(new org.jfree.chart.plot.ValueMarker(
                75, new Color(255, 87, 34), new BasicStroke(1.5f)));

        return chart;
    }

    /**
     * Bar chart: student CGPA distribution.
     */
    public JFreeChart createCgpaBarChart() {
        List<Object[]> deptData = studentService.getStudentCountByDepartment();
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        // Buckets: 0-4, 4-6, 6-7, 7-8, 8-9, 9-10
        int[] buckets = new int[6];
        List<com.smartcampus.model.Student> students = studentService.getAllStudents();
        for (com.smartcampus.model.Student s : students) {
            double cgpa = s.getCgpa();
            if      (cgpa < 4) buckets[0]++;
            else if (cgpa < 6) buckets[1]++;
            else if (cgpa < 7) buckets[2]++;
            else if (cgpa < 8) buckets[3]++;
            else if (cgpa < 9) buckets[4]++;
            else               buckets[5]++;
        }

        String[] labels = {"<4.0", "4.0-5.9", "6.0-6.9", "7.0-7.9", "8.0-8.9", "9.0-10"};
        for (int i = 0; i < labels.length; i++) {
            dataset.addValue(buckets[i], "Students", labels[i]);
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "CGPA Distribution",
                "CGPA Range", "Number of Students",
                dataset, PlotOrientation.VERTICAL, false, true, false);

        styleBarChart(chart, dataset);
        return chart;
    }

    /**
     * Bar chart: attendance trend over time for a subject (last 30 days).
     */
    public JFreeChart createAttendanceTrendBarChart(int subjectId, String subjectName) {
        List<Object[]> trend = attendanceService.getDailyAttendanceTrend(subjectId, 30);
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (Object[] row : trend) {
            LocalDate date = (LocalDate) row[0];
            String label = date.getDayOfMonth() + "/" + date.getMonthValue();
            dataset.addValue((int) row[1], "Present", label);
            dataset.addValue((int) row[2], "Absent",  label);
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "Attendance Trend (30 days) - " + subjectName,
                "Date", "Students",
                dataset, PlotOrientation.VERTICAL, true, true, false);

        CategoryPlot plot = chart.getCategoryPlot();
        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, SUCCESS);
        renderer.setSeriesPaint(1, DANGER);
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setDrawBarOutline(false);

        styleChartBase(chart, plot);
        return chart;
    }

    /**
     * Bar chart: hourly network bandwidth usage.
     */
    public JFreeChart createNetworkBandwidthBarChart() {
        List<Object[]> data = networkService.getHourlyBandwidthTrend();
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        // Fill all 24 hours
        int[] bw = new int[24];
        for (Object[] row : data) bw[(int) row[0]] = (int) Math.round((double) row[1]);
        for (int h = 0; h < 24; h++) {
            dataset.addValue(bw[h], "Bandwidth (MB)", h + ":00");
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "Network Bandwidth Usage (Hourly)",
                "Hour", "Bandwidth (MB)",
                dataset, PlotOrientation.VERTICAL, false, true, false);

        CategoryPlot plot = chart.getCategoryPlot();
        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, PRIMARY);
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setDrawBarOutline(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new Font("SansSerif", Font.PLAIN, 8));
        domainAxis.setCategoryLabelPositions(
                org.jfree.chart.axis.CategoryLabelPositions.UP_45);

        styleChartBase(chart, plot);
        return chart;
    }

    // ----------------------------------------------------------------
    // LINE CHART
    // ----------------------------------------------------------------

    /**
     * Line chart: attendance trend for a specific student across days.
     */
    public JFreeChart createStudentAttendanceTrendLineChart(int subjectId) {
        List<Object[]> trend = attendanceService.getDailyAttendanceTrend(subjectId, 20);
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (Object[] row : trend) {
            LocalDate d = (LocalDate) row[0];
            String label = d.getDayOfMonth() + "/" + d.getMonthValue();
            dataset.addValue((int) row[1], "Present", label);
        }

        JFreeChart chart = ChartFactory.createLineChart(
                "Daily Attendance Trend",
                "Date", "Present Students",
                dataset, PlotOrientation.VERTICAL, false, true, false);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(LIGHT_BG);
        plot.setDomainGridlinePaint(GRID_LINE);
        plot.setRangeGridlinePaint(GRID_LINE);

        org.jfree.chart.renderer.category.LineAndShapeRenderer renderer =
                (org.jfree.chart.renderer.category.LineAndShapeRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, ACCENT);
        renderer.setSeriesStroke(0, new BasicStroke(2.5f));
        renderer.setSeriesShapesVisible(0, true);

        styleChart(chart);
        return chart;
    }

    // ----------------------------------------------------------------
    // CHART STYLING HELPERS
    // ----------------------------------------------------------------

    private void styleBarChart(JFreeChart chart, DefaultCategoryDataset dataset) {
        CategoryPlot plot = chart.getCategoryPlot();
        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, ACCENT);
        renderer.setBarPainter(new StandardBarPainter());
        renderer.setDrawBarOutline(false);
        renderer.setMaximumBarWidth(0.08);
        styleChartBase(chart, plot);
    }

    private void styleChartBase(JFreeChart chart, CategoryPlot plot) {
        plot.setBackgroundPaint(LIGHT_BG);
        plot.setDomainGridlinePaint(GRID_LINE);
        plot.setRangeGridlinePaint(GRID_LINE);
        plot.setOutlinePaint(null);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new Font("SansSerif", Font.PLAIN, 9));
        domainAxis.setLabelFont(new Font("SansSerif", Font.BOLD, 11));

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setLabelFont(new Font("SansSerif", Font.BOLD, 11));
        rangeAxis.setTickLabelFont(new Font("SansSerif", Font.PLAIN, 10));

        styleChart(chart);
    }

    private void styleChart(JFreeChart chart) {
        chart.setBackgroundPaint(Color.WHITE);
        chart.getTitle().setFont(new Font("SansSerif", Font.BOLD, 14));
        chart.getTitle().setPaint(PRIMARY);
        if (chart.getLegend() != null) {
            chart.getLegend().setItemFont(new Font("SansSerif", Font.PLAIN, 10));
            chart.getLegend().setBackgroundPaint(Color.WHITE);
        }
    }
}
