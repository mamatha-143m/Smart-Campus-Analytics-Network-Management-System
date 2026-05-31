package com.smartcampus.controller;

import com.smartcampus.model.Department;
import com.smartcampus.model.Student;
import com.smartcampus.service.DepartmentService;
import com.smartcampus.service.ReportService;
import com.smartcampus.service.StudentService;
import com.smartcampus.utils.AppLogger;
import com.smartcampus.utils.ValidationUtils;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;

import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

/**
 * StudentController - manages Add/Edit/Delete/Search for students.
 *
 * @author Smart Campus Team
 */
public class StudentController implements Initializable {

    @FXML private TextField  searchField;
    @FXML private ComboBox<Department> deptFilterCombo;
    @FXML private ComboBox<String>     semFilterCombo;
    @FXML private Label      countLabel;

    @FXML private TableView<Student>              studentTable;
    @FXML private TableColumn<Student, Integer>   colId;
    @FXML private TableColumn<Student, String>    colStudId;
    @FXML private TableColumn<Student, String>    colName;
    @FXML private TableColumn<Student, String>    colDept;
    @FXML private TableColumn<Student, Integer>   colSem;
    @FXML private TableColumn<Student, String>    colSection;
    @FXML private TableColumn<Student, Double>    colCgpa;
    @FXML private TableColumn<Student, String>    colEmail;
    @FXML private TableColumn<Student, String>    colPhone;
    @FXML private TableColumn<Student, String>    colAdmDate;
    @FXML private TableColumn<Student, Void>      colActions;

    private final StudentService    studentService = new StudentService();
    private final DepartmentService deptService    = new DepartmentService();
    private final ReportService     reportService  = new ReportService();
    private static final AppLogger  logger         = AppLogger.getInstance();

    private ObservableList<Student> masterList = FXCollections.observableArrayList();
    private List<Department> departments;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        departments = deptService.getAllDepartments();

        // Set up department filter
        deptFilterCombo.getItems().add(null);
        deptFilterCombo.getItems().addAll(departments);
        deptFilterCombo.setConverter(new javafx.util.StringConverter<>() {
            public String toString(Department d)   { return d == null ? "All Departments" : d.getName(); }
            public Department fromString(String s)  { return null; }
        });
        deptFilterCombo.setValue(null);

        // Semester filter
        semFilterCombo.getItems().add(null);
        for (int i = 1; i <= 8; i++) semFilterCombo.getItems().add("Sem " + i);
        semFilterCombo.setConverter(new javafx.util.StringConverter<>() {
            public String toString(String s)   { return s == null ? "All Semesters" : s; }
            public String fromString(String s) { return s; }
        });

        // Table columns
        colId     .setCellValueFactory(new PropertyValueFactory<>("id"));
        colStudId .setCellValueFactory(new PropertyValueFactory<>("studentId"));
        colName   .setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colDept   .setCellValueFactory(new PropertyValueFactory<>("departmentName"));
        colSem    .setCellValueFactory(new PropertyValueFactory<>("semester"));
        colSection.setCellValueFactory(new PropertyValueFactory<>("section"));
        colCgpa   .setCellValueFactory(new PropertyValueFactory<>("cgpa"));
        colEmail  .setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone  .setCellValueFactory(new PropertyValueFactory<>("phone"));
        colAdmDate.setCellValueFactory(d ->
                new javafx.beans.property.SimpleStringProperty(
                        d.getValue().getAdmissionDate() != null
                                ? d.getValue().getAdmissionDate().toString() : "-"));

        // CGPA formatted
        colCgpa.setCellFactory(tc -> new TableCell<>() {
            @Override protected void updateItem(Double v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : String.format("%.2f", v));
            }
        });

        // Actions column
        addActionsColumn();

        // Load data
        loadStudents();
    }

    private void loadStudents() {
        new Thread(() -> {
            List<Student> students = studentService.getAllStudents();
            Platform.runLater(() -> {
                masterList.setAll(students);
                studentTable.setItems(masterList);
                updateCount(students.size());
            });
        }).start();
    }

    @FXML
    public void handleSearch() {
        String keyword = searchField.getText().trim().toLowerCase();
        Department deptFilter = deptFilterCombo.getValue();
        String semFilter = semFilterCombo.getValue();

        List<Student> filtered = masterList.stream().filter(s -> {
            boolean matchKw = keyword.isEmpty()
                    || s.getFullName().toLowerCase().contains(keyword)
                    || s.getStudentId().toLowerCase().contains(keyword)
                    || s.getEmail().toLowerCase().contains(keyword)
                    || (s.getDepartmentName() != null && s.getDepartmentName().toLowerCase().contains(keyword));

            boolean matchDept = deptFilter == null || s.getDepartmentId() == deptFilter.getId();

            boolean matchSem = semFilter == null;
            if (!matchSem) {
                try {
                    int sem = Integer.parseInt(semFilter.replace("Sem ", ""));
                    matchSem = s.getSemester() == sem;
                } catch (NumberFormatException e) { matchSem = true; }
            }

            return matchKw && matchDept && matchSem;
        }).collect(Collectors.toList());

        studentTable.setItems(FXCollections.observableArrayList(filtered));
        updateCount(filtered.size());
    }

    @FXML
    public void clearFilters() {
        searchField.clear();
        deptFilterCombo.setValue(null);
        semFilterCombo.setValue(null);
        studentTable.setItems(masterList);
        updateCount(masterList.size());
    }

    @FXML
    public void openAddDialog() {
        showStudentDialog(null);
    }

    @FXML
    public void exportPDF() {
        new Thread(() -> {
            String path = reportService.generateStudentReportPDF(masterList);
            Platform.runLater(() -> {
                if (path != null) showInfo("PDF Report", "Saved to:\n" + path);
                else showError("Export Failed", "Could not generate PDF.");
            });
        }).start();
    }

    @FXML
    public void exportCSV() {
        new Thread(() -> {
            String path = reportService.exportStudentsCSV(masterList);
            Platform.runLater(() -> {
                if (path != null) showInfo("CSV Export", "Saved to:\n" + path);
                else showError("Export Failed", "Could not generate CSV.");
            });
        }).start();
    }

    // ----------------------------------------------------------------
    // Actions column with Edit / Delete buttons
    // ----------------------------------------------------------------
    private void addActionsColumn() {
        colActions.setCellFactory(tc -> new TableCell<>() {
            private final Button editBtn   = new Button("✏ Edit");
            private final Button deleteBtn = new Button("🗑 Del");
            private final HBox box = new HBox(6, editBtn, deleteBtn);

            {
                editBtn  .setStyle("-fx-font-size:10px; -fx-padding:3 8; -fx-background-color:#1565c0; -fx-text-fill:white; -fx-background-radius:4;");
                deleteBtn.setStyle("-fx-font-size:10px; -fx-padding:3 8; -fx-background-color:#c62828; -fx-text-fill:white; -fx-background-radius:4;");

                editBtn.setOnAction(e -> {
                    Student s = getTableView().getItems().get(getIndex());
                    showStudentDialog(s);
                });
                deleteBtn.setOnAction(e -> {
                    Student s = getTableView().getItems().get(getIndex());
                    confirmDelete(s);
                });
            }

            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : box);
            }
        });
    }

    // ----------------------------------------------------------------
    // Add/Edit Dialog
    // ----------------------------------------------------------------
    private void showStudentDialog(Student existing) {
        boolean isEdit = existing != null;
        Dialog<Student> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Edit Student" : "Add New Student");
        dialog.setHeaderText(isEdit ? "Update student details" : "Enter new student details");

        // Form fields
        TextField tfStudId   = new TextField(isEdit ? existing.getStudentId()  : "");
        TextField tfName     = new TextField(isEdit ? existing.getFullName()   : "");
        TextField tfEmail    = new TextField(isEdit ? existing.getEmail()      : "");
        TextField tfPhone    = new TextField(isEdit ? existing.getPhone()      : "");
        ComboBox<Department> cbDept = new ComboBox<>(FXCollections.observableArrayList(departments));
        cbDept.setConverter(new javafx.util.StringConverter<>() {
            public String toString(Department d)    { return d == null ? "" : d.getName(); }
            public Department fromString(String s)  { return null; }
        });
        if (isEdit) {
            for (Department d : departments) {
                if (d.getId() == existing.getDepartmentId()) { cbDept.setValue(d); break; }
            }
        }
        ComboBox<Integer> cbSem = new ComboBox<>(FXCollections.observableArrayList(1,2,3,4,5,6,7,8));
        cbSem.setValue(isEdit ? existing.getSemester() : 1);
        TextField tfSection  = new TextField(isEdit ? existing.getSection() : "A");
        TextField tfCgpa     = new TextField(isEdit ? String.valueOf(existing.getCgpa()) : "0.00");
        DatePicker dpAdm     = new DatePicker(isEdit && existing.getAdmissionDate() != null
                ? existing.getAdmissionDate() : LocalDate.now());

        if (isEdit) tfStudId.setEditable(false); // cannot change primary ID

        // Layout
        GridPane grid = new GridPane();
        grid.setHgap(12); grid.setVgap(10);
        grid.setPadding(new Insets(16));

        int row = 0;
        addFormRow(grid, row++, "Student ID *",  tfStudId);
        addFormRow(grid, row++, "Full Name *",   tfName);
        addFormRow(grid, row++, "Email *",       tfEmail);
        addFormRow(grid, row++, "Phone",         tfPhone);
        addFormRow(grid, row++, "Department *",  cbDept);
        addFormRow(grid, row++, "Semester *",    cbSem);
        addFormRow(grid, row++, "Section",       tfSection);
        addFormRow(grid, row++, "CGPA",          tfCgpa);
        addFormRow(grid, row++, "Admission Date",dpAdm);

        Label errLbl = new Label();
        errLbl.setStyle("-fx-text-fill:#c62828; -fx-font-size:12px;");
        grid.add(errLbl, 0, row, 2, 1);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().setPrefWidth(460);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setStyle("-fx-background-color:#1565c0; -fx-text-fill:white;");

        dialog.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;
            // Validate
            if (ValidationUtils.isNullOrBlank(tfStudId.getText())) { errLbl.setText("Student ID is required."); return null; }
            if (ValidationUtils.isNullOrBlank(tfName.getText()))   { errLbl.setText("Full Name is required."); return null; }
            if (!ValidationUtils.isValidEmail(tfEmail.getText()))   { errLbl.setText("Invalid email address."); return null; }
            if (cbDept.getValue() == null)                          { errLbl.setText("Please select a department."); return null; }

            double cgpa;
            try { cgpa = Double.parseDouble(tfCgpa.getText()); }
            catch (NumberFormatException ex) { errLbl.setText("CGPA must be a number (0.0 - 10.0)."); return null; }
            if (!ValidationUtils.isValidCgpa(cgpa)) { errLbl.setText("CGPA must be between 0.0 and 10.0."); return null; }

            Student s = isEdit ? existing : new Student();
            s.setStudentId(tfStudId.getText().trim().toUpperCase());
            s.setFullName(tfName.getText().trim());
            s.setEmail(tfEmail.getText().trim().toLowerCase());
            s.setPhone(tfPhone.getText().trim());
            s.setDepartmentId(cbDept.getValue().getId());
            s.setDepartmentName(cbDept.getValue().getName());
            s.setSemester(cbSem.getValue());
            s.setSection(tfSection.getText().trim().toUpperCase());
            s.setCgpa(cgpa);
            s.setAdmissionDate(dpAdm.getValue());
            return s;
        });

        Optional<Student> result = dialog.showAndWait();
        result.ifPresent(s -> {
            if (isEdit) {
                if (studentService.updateStudent(s)) {
                    loadStudents();
                    showInfo("Success", "Student updated successfully.");
                } else {
                    showError("Error", "Failed to update student.");
                }
            } else {
                int id = studentService.addStudent(s);
                if (id > 0) {
                    loadStudents();
                    showInfo("Success", "Student added with ID: " + id);
                } else {
                    showError("Error", "Failed to add student. Check if Student ID or Email already exists.");
                }
            }
        });
    }

    private void confirmDelete(Student s) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Student");
        confirm.setHeaderText("Delete " + s.getFullName() + "?");
        confirm.setContentText("This will mark the student as inactive. This action can be reversed from the database.");
        confirm.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.OK) {
                if (studentService.deleteStudent(s.getId())) {
                    loadStudents();
                    showInfo("Deleted", "Student removed successfully.");
                } else {
                    showError("Error", "Could not delete student.");
                }
            }
        });
    }

    private void addFormRow(GridPane grid, int row, String label, javafx.scene.Node field) {
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-weight:bold; -fx-font-size:12px;");
        grid.add(lbl, 0, row);
        grid.add(field, 1, row);
        if (field instanceof TextField tf) tf.setPrefWidth(260);
        if (field instanceof ComboBox<?> cb) cb.setPrefWidth(260);
        if (field instanceof DatePicker dp) dp.setPrefWidth(260);
    }

    private void updateCount(int n) { countLabel.setText(n + " student(s)"); }
    private void showInfo(String t, String m)  { new Alert(Alert.AlertType.INFORMATION, m).showAndWait(); }
    private void showError(String t, String m) { Alert a = new Alert(Alert.AlertType.ERROR, m); a.setTitle(t); a.showAndWait(); }
}
