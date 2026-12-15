package com.ebs;

import javafx.application.Application;
import javafx.animation.PauseTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.print.PrinterJob;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

public class App extends Application {

    private static final String PAYMENT_UPI_ID = AppConfig.get("EBS_PAYMENT_UPI_ID", "").trim();
    private Stage primaryStage;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        this.primaryStage.setTitle("Electricity Billing System");
        this.primaryStage.getIcons().add(createAppIcon());
        this.primaryStage.setMinWidth(760);
        this.primaryStage.setMinHeight(560);
        showLoginScene();
        this.primaryStage.show();
    }

    private WritableImage createAppIcon() {
        WritableImage icon = new WritableImage(64, 64);
        PixelWriter writer = icon.getPixelWriter();
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                double dx = x - 32;
                double dy = y - 32;
                double distance = Math.sqrt(dx * dx + dy * dy);
                if (distance <= 30) {
                    writer.setColor(x, y, Color.web(distance < 26 ? "#14243a" : "#d7b66a"));
                } else {
                    writer.setColor(x, y, Color.TRANSPARENT);
                }
            }
        }
        for (int y = 8; y < 56; y++) {
            int left = 34 - (y / 8);
            int right = 34 + (y / 12);
            for (int x = left; x <= right; x++) {
                if (x >= 0 && x < 64) {
                    writer.setColor(x, y, Color.web("#f3d58a"));
                }
            }
        }
        return icon;
    }

    private HBox createBrandMark(boolean large) {
        StackPane logo = new StackPane();
        logo.getStyleClass().add(large ? "brand-logo-large" : "brand-logo");
        Label bolt = new Label("\u26A1");
        bolt.getStyleClass().add(large ? "brand-logo-bolt-large" : "brand-logo-bolt");
        logo.getChildren().add(bolt);

        VBox text = new VBox(1);
        Label name = new Label("ELECTRA");
        name.getStyleClass().add(large ? "brand-name-large" : "brand-name");
        Label subtitle = new Label("Electricity Billing");
        subtitle.getStyleClass().add(large ? "brand-subtitle-large" : "brand-subtitle");
        text.getChildren().addAll(name, subtitle);

        HBox mark = new HBox(10, logo, text);
        mark.setAlignment(Pos.CENTER_LEFT);
        return mark;
    }

    private Scene wrapWithStylesheet(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        var css = getClass().getResource("/css/style.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }
        return scene;
    }

    private void showLoginScene() {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-card");
        card.setMaxWidth(420);

        HBox loginBrand = createBrandMark(true);
        loginBrand.setAlignment(Pos.CENTER);
        loginBrand.setMaxWidth(Double.MAX_VALUE);

        Label title = new Label("Welcome Back");
        title.getStyleClass().add("section-title");
        title.setAlignment(Pos.CENTER);
        title.setMaxWidth(Double.MAX_VALUE);
        Label sub = new Label("Sign in with your account");
        sub.getStyleClass().add("muted-label");
        sub.setAlignment(Pos.CENTER);
        sub.setMaxWidth(Double.MAX_VALUE);

        TextField tfUser = new TextField();
        tfUser.setPromptText("Username");
        PasswordField pfPass = new PasswordField();
        pfPass.setPromptText("Password");
        ComboBox<String> cbRole = new ComboBox<>(FXCollections.observableArrayList("Admin", "Customer"));
        cbRole.setValue("Admin");
        cbRole.setMaxWidth(Double.MAX_VALUE);

        Button btnLogin = new Button("Login");
        btnLogin.getStyleClass().add("gold-btn");
        btnLogin.setMaxWidth(Double.MAX_VALUE);

        Button btnSignup = new Button("Signup");
        btnSignup.getStyleClass().add("nav-btn");
        btnSignup.setMaxWidth(Double.MAX_VALUE);

        btnLogin.setOnAction(e -> {
            String username = tfUser.getText();
            String password = pfPass.getText();
            String usertype = cbRole.getValue();
            try {
                database db = new database();
                String query = "select * from signup where username = '" + username + "' and password = '" + password + "' and usertype = '" + usertype + "'";
                ResultSet rs = db.s.executeQuery(query);
                if (rs.next()) {
                    String meterNo = rs.getString("meter_no");
                    showMainScene(usertype, meterNo);
                } else {
                    alert(Alert.AlertType.ERROR, "Invalid Login");
                }
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, ex.getMessage());
            }
        });

        btnSignup.setOnAction(e -> showSignupScene());

        card.getChildren().addAll(
                loginBrand, title, sub,
                new Label("Username"), tfUser,
                new Label("Password"), pfPass,
                new Label("Login As"), cbRole,
                btnLogin, btnSignup
        );

        StackPane root = new StackPane(card);
        root.getStyleClass().add("login-screen");
        root.setPadding(new Insets(24));
        primaryStage.setScene(wrapWithStylesheet(root, 960, 660));
    }

    private void showSignupScene() {
        VBox card = new VBox(10);
        card.getStyleClass().add("surface-card");
        card.setMaxWidth(440);

        Label title = new Label("Create Account");
        title.getStyleClass().add("section-title");

        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList("Customer", "Admin"));
        cbType.setValue("Customer");
        cbType.setMaxWidth(Double.MAX_VALUE);

        TextField tfMeter = new TextField();
        tfMeter.setPromptText("Meter Number");
        Label lblMeterStatus = new Label();
        lblMeterStatus.getStyleClass().add("muted-label");
        TextField tfUser = new TextField();
        tfUser.setPromptText("Username");
        TextField tfName = new TextField();
        tfName.setPromptText("Name");
        tfName.setEditable(false);
        PasswordField pfPass = new PasswordField();
        pfPass.setPromptText("Password");

        PauseTransition meterLookupDelay = new PauseTransition(Duration.millis(350));
        meterLookupDelay.setOnFinished(e -> {
            String meterNo = tfMeter.getText().trim();
            if (meterNo.isEmpty() || !"Customer".equals(cbType.getValue())) {
                return;
            }
            String lookupSql = "select nc.name, s.username from new_customer nc "
                    + "left join signup s on s.meter_no = nc.meter_no where nc.meter_no = ? limit 1";
            try (database db = new database();
                 PreparedStatement statement = db.c.prepareStatement(lookupSql)) {
                statement.setString(1, meterNo);
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        String customerName = rs.getString("name");
                        String savedUsername = rs.getString("username");
                        tfName.setText(customerName);
                        tfUser.setText(savedUsername == null || savedUsername.isBlank()
                                ? customerName : savedUsername);
                        lblMeterStatus.setText("Customer found. Username filled in.");
                        lblMeterStatus.getStyleClass().remove("error-label");
                        if (!lblMeterStatus.getStyleClass().contains("success-label")) {
                            lblMeterStatus.getStyleClass().add("success-label");
                        }
                    } else {
                        tfName.clear();
                        tfUser.clear();
                        lblMeterStatus.setText("Meter number not found. Contact the administrator.");
                        lblMeterStatus.getStyleClass().remove("success-label");
                        if (!lblMeterStatus.getStyleClass().contains("error-label")) {
                            lblMeterStatus.getStyleClass().add("error-label");
                        }
                    }
                }
            } catch (Exception ex) {
                lblMeterStatus.setText("Database lookup failed: " + ex.getMessage());
                lblMeterStatus.getStyleClass().remove("success-label");
                if (!lblMeterStatus.getStyleClass().contains("error-label")) {
                    lblMeterStatus.getStyleClass().add("error-label");
                }
            }
        });

        tfMeter.textProperty().addListener((observable, oldValue, newValue) -> {
            meterLookupDelay.stop();
            tfName.clear();
            tfUser.clear();
            lblMeterStatus.setText("");
            lblMeterStatus.getStyleClass().removeAll("success-label", "error-label");
            if ("Customer".equals(cbType.getValue()) && newValue != null && !newValue.isBlank()) {
                meterLookupDelay.playFromStart();
            }
        });

        cbType.setOnAction(e -> {
            boolean isCustomer = "Customer".equals(cbType.getValue());
            tfMeter.setDisable(!isCustomer);
            tfName.setEditable(!isCustomer);
            if (!isCustomer) {
                meterLookupDelay.stop();
                tfMeter.clear();
                tfUser.clear();
                tfName.clear();
                lblMeterStatus.setText("");
                lblMeterStatus.getStyleClass().removeAll("success-label", "error-label");
            }
        });

        Button btnCreate = new Button("Create");
        btnCreate.getStyleClass().add("gold-btn");
        btnCreate.setMaxWidth(Double.MAX_VALUE);

        Button btnBack = new Button("Back");
        btnBack.getStyleClass().add("nav-btn");
        btnBack.setMaxWidth(Double.MAX_VALUE);

        btnCreate.setOnAction(e -> {
            String usertype = cbType.getValue();
            String meterNo = tfMeter.getText().trim();
            String username = tfUser.getText().trim();
            String name = tfName.getText().trim();
            String password = pfPass.getText();
            if (username.isEmpty() || name.isEmpty() || password.isEmpty()) {
                alert(Alert.AlertType.ERROR, "Please complete all required fields.");
                return;
            }
            try {
                if ("Admin".equals(usertype)) {
                    String insertSql = "insert into signup (meter_no, username, name, password, usertype) values (?, ?, ?, ?, ?)";
                    try (database db = new database();
                         PreparedStatement statement = db.c.prepareStatement(insertSql)) {
                        statement.setString(1, "");
                        statement.setString(2, username);
                        statement.setString(3, name);
                        statement.setString(4, password);
                        statement.setString(5, usertype);
                        statement.executeUpdate();
                    }
                } else {
                    if (meterNo.isEmpty()) {
                        alert(Alert.AlertType.ERROR, "Enter your registered meter number.");
                        return;
                    }
                    String customerName;
                    String customerSql = "select name from new_customer where meter_no = ?";
                    try (database db = new database();
                         PreparedStatement statement = db.c.prepareStatement(customerSql)) {
                        statement.setString(1, meterNo);
                        try (ResultSet rs = statement.executeQuery()) {
                            if (!rs.next()) {
                                alert(Alert.AlertType.ERROR, "Meter number not found. Contact the administrator.");
                                return;
                            }
                            customerName = rs.getString("name");
                        }
                    }

                    String findSql = "select 1 from signup where meter_no = ? limit 1";
                    String updateSql = "update signup set username = ?, name = ?, password = ?, usertype = ? where meter_no = ?";
                    String insertSql = "insert into signup (meter_no, username, name, password, usertype) values (?, ?, ?, ?, ?)";
                    try (database db = new database()) {
                        db.c.setAutoCommit(false);
                        try {
                            boolean accountExists;
                            try (PreparedStatement find = db.c.prepareStatement(findSql)) {
                                find.setString(1, meterNo);
                                try (ResultSet rs = find.executeQuery()) {
                                    accountExists = rs.next();
                                }
                            }
                            String sql = accountExists ? updateSql : insertSql;
                            try (PreparedStatement statement = db.c.prepareStatement(sql)) {
                                if (accountExists) {
                                    statement.setString(1, username);
                                    statement.setString(2, customerName);
                                    statement.setString(3, password);
                                    statement.setString(4, usertype);
                                    statement.setString(5, meterNo);
                                } else {
                                    statement.setString(1, meterNo);
                                    statement.setString(2, username);
                                    statement.setString(3, customerName);
                                    statement.setString(4, password);
                                    statement.setString(5, usertype);
                                }
                                statement.executeUpdate();
                            }
                            db.c.commit();
                        } catch (Exception ex) {
                            db.c.rollback();
                            throw ex;
                        }
                    }
                }
                alert(Alert.AlertType.INFORMATION, "Account Created Successfully");
                showLoginScene();
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, ex.getMessage());
            }
        });

        btnBack.setOnAction(e -> showLoginScene());

        card.getChildren().addAll(
                title,
                new Label("Create Account As"), cbType,
                new Label("Meter No"), tfMeter, lblMeterStatus,
                new Label("Username"), tfUser,
                new Label("Name"), tfName,
                new Label("Password"), pfPass,
                btnCreate, btnBack
        );

        ScrollPane sp = new ScrollPane(new StackPane(card));
        sp.setFitToWidth(true);
        sp.setFitToHeight(true);
        primaryStage.setScene(wrapWithStylesheet(sp, 960, 680));
    }

    private void showMainScene(String usertype, String meterNo) {
        BorderPane root = new BorderPane();

        HBox topbar = new HBox(16);
        topbar.getStyleClass().add("topbar");
        topbar.setAlignment(Pos.CENTER_LEFT);
        HBox brandMark = createBrandMark(false);
        brandMark.setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label roleLbl = new Label("Role: " + usertype);
        roleLbl.getStyleClass().add("muted-label");
        Label logoutIcon = new Label("\u21AA");
        logoutIcon.getStyleClass().add("nav-icon");
        Button btnLogout = new Button("Logout", logoutIcon);
        btnLogout.getStyleClass().add("nav-btn");
        btnLogout.setOnAction(e -> showLoginScene());
        topbar.getChildren().addAll(brandMark, spacer, roleLbl, btnLogout);

        VBox sidebar = new VBox(10);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(220);

        StackPane centerHolder = new StackPane();
        centerHolder.setPadding(new Insets(20));

        ScrollPane scrollCenter = new ScrollPane(centerHolder);
        scrollCenter.setFitToWidth(true);
        scrollCenter.setFitToHeight(true);

        if ("Admin".equalsIgnoreCase(usertype)) {
            Button bNew = navButton("New Customer");
            Button bCust = navButton("Customer Details");
            Button bDep = navButton("Deposit Details");
            Button bCalc = navButton("Calculate Bill");

            bNew.setOnAction(e -> centerHolder.getChildren().setAll(newCustomerPane()));
            bCust.setOnAction(e -> centerHolder.getChildren().setAll(customerDetailsPane()));
            bDep.setOnAction(e -> centerHolder.getChildren().setAll(depositDetailsPane()));
            bCalc.setOnAction(e -> centerHolder.getChildren().setAll(calculateBillPane()));

            sidebar.getChildren().addAll(bNew, bCust, bDep, bCalc);
            centerHolder.getChildren().setAll(newCustomerPane());
        } else {
            Button bView = navButton("View Information");
            Button bUpd = navButton("Update Information");
            Button bPay = navButton("Pay Bill");
            Button bBill = navButton("Bill Details");
            Button bGen = navButton("Generate Bill");

            bView.setOnAction(e -> centerHolder.getChildren().setAll(viewInformationPane(meterNo)));
            bUpd.setOnAction(e -> centerHolder.getChildren().setAll(updateInformationPane(meterNo)));
            bPay.setOnAction(e -> centerHolder.getChildren().setAll(payBillPane(meterNo)));
            bBill.setOnAction(e -> centerHolder.getChildren().setAll(billDetailsPane(meterNo)));
            bGen.setOnAction(e -> centerHolder.getChildren().setAll(generateBillPane(meterNo)));

            sidebar.getChildren().addAll(bView, bUpd, bPay, bBill, bGen);
            centerHolder.getChildren().setAll(viewInformationPane(meterNo));
        }

        root.setTop(topbar);
        root.setLeft(sidebar);
        root.setCenter(scrollCenter);

        primaryStage.setScene(wrapWithStylesheet(root, 1180, 740));
    }

    private Button navButton(String text) {
        Button btn = new Button(text);
        btn.getStyleClass().add("nav-btn");
        Label icon = new Label(switch (text) {
            case "New Customer" -> "\u2795";
            case "Customer Details", "View Information" -> "\u25A3";
            case "Deposit Details", "Pay Bill" -> "\u25CE";
            case "Calculate Bill", "Generate Bill" -> "\u26A1";
            case "Update Information" -> "\u27F3";
            case "Bill Details" -> "\u25A6";
            default -> "\u2022";
        });
        icon.getStyleClass().add("nav-icon");
        btn.setGraphic(icon);
        btn.setGraphicTextGap(12);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        return btn;
    }

    private VBox newCustomerPane() {
        VBox card = new VBox(14);
        card.getStyleClass().add("surface-card");

        Label title = new Label("New Customer & Meter Info");
        title.getStyleClass().add("section-title");

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(10);

        String randomMeter = String.valueOf(Math.abs(new Random().nextInt(1000000)));
        TextField tfName = new TextField();
        TextField tfMeter = new TextField(randomMeter);
        tfMeter.setEditable(false);
        TextField tfAddr = new TextField();
        TextField tfCity = new TextField();
        TextField tfState = new TextField();
        TextField tfEmail = new TextField();
        TextField tfPhone = new TextField();

        ComboBox<String> cbLoc = new ComboBox<>(FXCollections.observableArrayList("Outside", "Inside"));
        cbLoc.setValue("Outside");
        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList("Electric Meter", "Solar Meter", "Smart Meter"));
        cbType.setValue("Electric Meter");
        ComboBox<String> cbPhase = new ComboBox<>(FXCollections.observableArrayList("011", "022", "033", "044", "055"));
        cbPhase.setValue("011");
        ComboBox<String> cbBillType = new ComboBox<>(FXCollections.observableArrayList("Normal", "Industrial"));
        cbBillType.setValue("Normal");

        addGridRow(grid, 0, "Customer Name", tfName, "Meter No", tfMeter);
        addGridRow(grid, 1, "Address", tfAddr, "City", tfCity);
        addGridRow(grid, 2, "State", tfState, "Email", tfEmail);
        addGridRow(grid, 3, "Phone No", tfPhone, "Meter Location", cbLoc);
        addGridRow(grid, 4, "Meter Type", cbType, "Phase Code", cbPhase);
        addGridRow(grid, 5, "Bill Type", cbBillType, "Days", new Label("30"));

        for (int i = 0; i < 2; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            grid.getColumnConstraints().add(cc);
        }

        Button btnNext = new Button("Next");
        btnNext.getStyleClass().add("gold-btn");
        btnNext.setOnAction(e -> {
            String sname = tfName.getText();
            String smeter = tfMeter.getText();
            String saddress = tfAddr.getText();
            String scity = tfCity.getText();
            String sstate = tfState.getText();
            String semail = tfEmail.getText();
            String sphone = tfPhone.getText();

            String slocation = cbLoc.getValue();
            String stype = cbType.getValue();
            String scode = cbPhase.getValue();
            String sbillType = cbBillType.getValue();
            String sdays = "30";

            try {
                database db = new database();
                String q1 = "insert into new_customer values('" + sname + "', '" + smeter + "', '" + saddress + "', '" + scity + "', '" + sstate + "', '" + semail + "', '" + sphone + "')";
                String q2 = "insert into meter_info values('" + smeter + "', '" + slocation + "', '" + stype + "', '" + scode + "', '" + sbillType + "', '" + sdays + "')";
                db.s.executeUpdate(q1);
                db.s.executeUpdate(q2);
                alert(Alert.AlertType.INFORMATION, "Customer Details Added Successfully");
                tfMeter.setText(String.valueOf(Math.abs(new Random().nextInt(1000000))));
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, ex.getMessage());
            }
        });

        card.getChildren().addAll(title, grid, btnNext);
        return card;
    }

    private VBox customerDetailsPane() {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-card");
        Label title = new Label("Customer Details");
        title.getStyleClass().add("section-title");

        TableView<ObservableList<String>> table = new TableView<>();
        String[] cols = {"name", "meter_no", "address", "city", "state", "email", "phone_no"};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().get(idx)));
            table.getColumns().add(col);
        }

        ObservableList<ObservableList<String>> rows = FXCollections.observableArrayList();
        try {
            database db = new database();
            ResultSet rs = db.s.executeQuery("select * from new_customer");
            while (rs.next()) {
                ObservableList<String> row = FXCollections.observableArrayList();
                for (String c : cols) {
                    row.add(rs.getString(c));
                }
                rows.add(row);
            }
        } catch (Exception ex) {
            alert(Alert.AlertType.ERROR, ex.getMessage());
        }
        table.setItems(rows);
        card.getChildren().addAll(title, table);
        return card;
    }

    private VBox calculateBillPane() {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-card");
        card.setMaxWidth(520);

        Label title = new Label("Calculate Bill");
        title.getStyleClass().add("section-title");

        ComboBox<String> cbMeter = new ComboBox<>();
        cbMeter.setMaxWidth(Double.MAX_VALUE);
        try {
            database db = new database();
            ResultSet rs = db.s.executeQuery("select * from new_customer");
            while (rs.next()) {
                cbMeter.getItems().add(rs.getString("meter_no"));
            }
        } catch (Exception ignored) {
        }

        ComboBox<String> cbMonth = new ComboBox<>(FXCollections.observableArrayList(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
        ));
        cbMonth.setValue("January");
        cbMonth.setMaxWidth(Double.MAX_VALUE);

        TextField tfUnits = new TextField();
        tfUnits.setPromptText("Units Consumed");

        Button btnSubmit = new Button("Submit");
        btnSubmit.getStyleClass().add("gold-btn");
        btnSubmit.setOnAction(e -> {
            String meterNo = cbMeter.getValue();
            String month = cbMonth.getValue();
            String unitsText = tfUnits.getText();
            try {
                int units = Integer.parseInt(unitsText);
                if (units < 0) {
                    alert(Alert.AlertType.ERROR, "Units cannot be negative");
                    return;
                }
                if (meterNo == null || meterNo.isBlank() || month == null) {
                    alert(Alert.AlertType.ERROR, "Please select a meter and month");
                    return;
                }
                int totalBill = units * 105;
                database db = new database();
                db.s.executeUpdate("delete from bill where meter_no = '" + meterNo + "' and month = '" + month + "'");
                String q = "insert into bill values('" + meterNo + "', '" + month + "', '" + units + "', '" + totalBill + "', 'Not Paid')";
                db.s.executeUpdate(q);
                alert(Alert.AlertType.INFORMATION, "Customer Bill Updated Successfully");
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, ex.getMessage());
            }
        });

        card.getChildren().addAll(title, new Label("Meter Number"), cbMeter, new Label("Month"), cbMonth, new Label("Units Consumed"), tfUnits, btnSubmit);
        return card;
    }

    private VBox depositDetailsPane() {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-card");
        Label title = new Label("Deposit Details");
        title.getStyleClass().add("section-title");

        TableView<ObservableList<String>> table = new TableView<>();
        String[] cols = {"meter_no", "month", "units", "total_bill", "status"};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().get(idx)));
            table.getColumns().add(col);
        }

        ObservableList<ObservableList<String>> rows = FXCollections.observableArrayList();
        try {
            database db = new database();
            ResultSet rs = db.s.executeQuery("select * from bill");
            while (rs.next()) {
                ObservableList<String> row = FXCollections.observableArrayList();
                for (String c : cols) {
                    row.add(rs.getString(c));
                }
                rows.add(row);
            }
        } catch (Exception ex) {
            alert(Alert.AlertType.ERROR, ex.getMessage());
        }
        table.setItems(rows);
        card.getChildren().addAll(title, table);
        return card;
    }

    private VBox viewInformationPane(String meterNo) {
        VBox card = new VBox(18);
        card.getStyleClass().add("surface-card");
        card.setMaxWidth(960);
        Label title = new Label("View Customer Information");
        title.getStyleClass().add("section-title");
        title.setMaxWidth(Double.MAX_VALUE);
        title.setAlignment(Pos.CENTER);
        Label subtitle = new Label("Your registered customer profile");
        subtitle.getStyleClass().add("muted-label");
        subtitle.setMaxWidth(Double.MAX_VALUE);
        subtitle.setAlignment(Pos.CENTER);

        FlowPane details = new FlowPane();
        details.getStyleClass().add("customer-info-grid");
        details.setHgap(14);
        details.setVgap(14);
        details.setMaxWidth(Double.MAX_VALUE);

        try {
            database db = new database();
            ResultSet rs = db.s.executeQuery("select * from new_customer where meter_no = '" + meterNo + "'");
            if (rs.next()) {
                String[] fields = {"name", "meter_no", "address", "city", "state", "email", "phone_no"};
                String[] labels = {"Customer Name", "Meter Number", "Address", "City", "State", "Email Address", "Phone Number"};
                for (int i = 0; i < fields.length; i++) {
                    Label fieldLabel = new Label(labels[i]);
                    fieldLabel.getStyleClass().add("customer-info-label");
                    String fieldValue = rs.getString(fields[i]);
                    Label valueLabel = new Label(fieldValue == null || fieldValue.isBlank() ? "-" : fieldValue);
                    valueLabel.getStyleClass().add("customer-info-value");
                    valueLabel.setWrapText(true);
                    VBox item = new VBox(8, fieldLabel, valueLabel);
                    item.getStyleClass().add("customer-info-item");
                    item.setMinWidth(190);
                    item.setPrefWidth(250);
                    item.setMaxWidth(380);
                    details.getChildren().add(item);
                }
            } else {
                Label notFound = new Label("Customer information was not found.");
                notFound.getStyleClass().add("muted-label");
                details.getChildren().add(notFound);
            }
        } catch (Exception ex) {
            alert(Alert.AlertType.ERROR, ex.getMessage());
        }

        card.getChildren().addAll(title, subtitle, details);
        return card;
    }

    private VBox updateInformationPane(String meterNo) {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-card");
        card.setMaxWidth(540);
        Label title = new Label("Update Customer Information");
        title.getStyleClass().add("section-title");

        TextField tfAddr = new TextField();
        TextField tfCity = new TextField();
        TextField tfState = new TextField();
        TextField tfEmail = new TextField();
        TextField tfPhone = new TextField();

        try {
            database db = new database();
            ResultSet rs = db.s.executeQuery("select * from new_customer where meter_no = '" + meterNo + "'");
            if (rs.next()) {
                tfAddr.setText(rs.getString("address"));
                tfCity.setText(rs.getString("city"));
                tfState.setText(rs.getString("state"));
                tfEmail.setText(rs.getString("email"));
                tfPhone.setText(rs.getString("phone_no"));
            }
        } catch (Exception ignored) {
        }

        Button btnUpdate = new Button("Update");
        btnUpdate.getStyleClass().add("gold-btn");
        btnUpdate.setOnAction(e -> {
            try {
                database db = new database();
                String q = "update new_customer set address = '" + tfAddr.getText() + "', city = '" + tfCity.getText() + "', state = '" + tfState.getText() + "', email = '" + tfEmail.getText() + "', phone_no = '" + tfPhone.getText() + "' where meter_no = '" + meterNo + "'";
                db.s.executeUpdate(q);
                alert(Alert.AlertType.INFORMATION, "User Information Updated Successfully");
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, ex.getMessage());
            }
        });

        card.getChildren().addAll(title, new Label("Address"), tfAddr, new Label("City"), tfCity, new Label("State"), tfState, new Label("Email"), tfEmail, new Label("Phone"), tfPhone, btnUpdate);
        return card;
    }

    private VBox payBillPane(String meterNo) {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-card");
        card.setMaxWidth(620);
        Label title = new Label("Pay Bill");
        title.getStyleClass().add("section-title");

        ComboBox<String> cbMonth = new ComboBox<>(FXCollections.observableArrayList(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
        ));
        cbMonth.setValue("January");
        cbMonth.setMaxWidth(Double.MAX_VALUE);

        Label lblUnits = new Label("Units: -");
        Label lblTotal = new Label("Total Bill: -");
        Label lblStatus = new Label("Status: -");
        int[] currentTotal = {-1};
        int[] currentUnits = {-1};
        String[] currentStatus = {"-"};
        String[] receiptPaymentMethod = {"UPI"};

        Button btnPay = new Button("Choose Payment");
        btnPay.getStyleClass().add("gold-btn");
        btnPay.setDisable(true);

        String[] selectedPaymentMethod = {null};
        Button phonePe = paymentMethodButton("PhonePe", "P", "payment-logo-phonepe");
        Button paytm = paymentMethodButton("Paytm", "P", "payment-logo-paytm");
        Button googlePay = paymentMethodButton("Google Pay", "G", "payment-logo-google");
        Button[] paymentOptions = {phonePe, paytm, googlePay};
        HBox paymentMethods = new HBox(10, paymentOptions);
        paymentMethods.setAlignment(Pos.CENTER);

        ImageView qrImage = new ImageView();
        qrImage.setFitWidth(220);
        qrImage.setFitHeight(220);
        qrImage.setPreserveRatio(true);
        StackPane qrFrame = new StackPane(qrImage);
        qrFrame.getStyleClass().add("qr-frame");

        Label lblPayAmount = new Label();
        lblPayAmount.getStyleClass().add("payment-amount");
        Label lblUpiId = new Label(PAYMENT_UPI_ID.isEmpty()
                ? "UPI payments are not configured"
                : "UPI ID: " + PAYMENT_UPI_ID);
        lblUpiId.getStyleClass().add("payment-upi");
        Label lblPaymentHint = new Label();
        lblPaymentHint.getStyleClass().add("muted-label");
        lblPaymentHint.setWrapText(true);
        Button btnConfirmPayment = new Button("Pay");
        btnConfirmPayment.getStyleClass().add("gold-btn");
        btnConfirmPayment.setMaxWidth(Double.MAX_VALUE);
        btnConfirmPayment.setDisable(true);
        btnConfirmPayment.setVisible(false);
        btnConfirmPayment.setManaged(false);

        Label lblReceiptStatus = new Label("Payment successful - your bill is ready.");
        lblReceiptStatus.getStyleClass().add("receipt-success");
        Button btnPrintBill = new Button("Print Bill");
        btnPrintBill.getStyleClass().add("gold-btn");
        Button btnDownloadBill = new Button("Download Bill");
        btnDownloadBill.getStyleClass().add("receipt-download-btn");
        HBox receiptActions = new HBox(10, btnPrintBill, btnDownloadBill);
        receiptActions.setAlignment(Pos.CENTER);
        VBox receiptPanel = new VBox(12, lblReceiptStatus, receiptActions);
        receiptPanel.getStyleClass().add("receipt-panel");
        receiptPanel.setVisible(false);
        receiptPanel.setManaged(false);

        VBox paymentPanel = new VBox(10,
                new Label("Choose a payment option"), paymentMethods, btnConfirmPayment,
                lblPaymentHint, qrFrame, lblUpiId, lblPayAmount
        );
        paymentPanel.getStyleClass().add("payment-panel");
        paymentPanel.setVisible(false);
        paymentPanel.setManaged(false);

        for (Button paymentOption : paymentOptions) {
            paymentOption.setOnAction(e -> {
                selectedPaymentMethod[0] = paymentOption.getAccessibleText();
                for (Button option : paymentOptions) {
                    option.getStyleClass().remove("selected");
                }
                paymentOption.getStyleClass().add("selected");
                lblPaymentHint.setText("Scan this QR code using " + selectedPaymentMethod[0]
                        + ". After completing payment, click Pay to update the bill status.");
                btnConfirmPayment.setText("Pay ₹" + currentTotal[0]);
                btnConfirmPayment.setDisable(false);
                btnConfirmPayment.setVisible(true);
                btnConfirmPayment.setManaged(true);
            });
        }

        Runnable loadBillInfo = () -> {
            paymentPanel.setVisible(false);
            paymentPanel.setManaged(false);
            receiptPanel.setVisible(false);
            receiptPanel.setManaged(false);
            selectedPaymentMethod[0] = null;
            for (Button option : paymentOptions) {
                option.getStyleClass().remove("selected");
            }
            btnConfirmPayment.setDisable(true);
            btnConfirmPayment.setVisible(false);
            btnConfirmPayment.setManaged(false);
            currentTotal[0] = -1;
            currentUnits[0] = -1;
            currentStatus[0] = "-";
            String querySql = "select units, status from bill where meter_no = ? and month = ?";
            try (database db = new database();
                 PreparedStatement query = db.c.prepareStatement(querySql)) {
                query.setString(1, meterNo);
                query.setString(2, cbMonth.getValue());
                int units;
                try (ResultSet rs = query.executeQuery()) {
                    if (!rs.next()) {
                        lblUnits.setText("Units: -");
                        lblTotal.setText("Total Bill: -");
                        lblStatus.setText("Status: No bill found");
                        btnPay.setDisable(true);
                        return;
                    }
                    units = Integer.parseInt(rs.getString("units"));
                    currentStatus[0] = rs.getString("status");
                }
                currentUnits[0] = units;
                currentTotal[0] = units * 105;
                try (PreparedStatement update = db.c.prepareStatement(
                        "update bill set total_bill = ? where meter_no = ? and month = ?")) {
                    update.setString(1, String.valueOf(currentTotal[0]));
                    update.setString(2, meterNo);
                    update.setString(3, cbMonth.getValue());
                    update.executeUpdate();
                }
                lblUnits.setText("Units: " + units);
                lblTotal.setText("Total Bill: ₹" + currentTotal[0]);
                lblStatus.setText("Status: " + currentStatus[0]);
                btnPay.setDisable("Paid".equalsIgnoreCase(currentStatus[0]));
                if ("Paid".equalsIgnoreCase(currentStatus[0])) {
                    receiptPanel.setVisible(true);
                    receiptPanel.setManaged(true);
                }
            } catch (Exception ex) {
                lblUnits.setText("Units: -");
                lblTotal.setText("Total Bill: -");
                lblStatus.setText("Status: Could not load bill");
                btnPay.setDisable(true);
                alert(Alert.AlertType.ERROR, ex.getMessage());
            }
        };

        btnPay.setOnAction(e -> {
            if (currentTotal[0] < 0 || "Paid".equalsIgnoreCase(currentStatus[0])) {
                return;
            }
            if (PAYMENT_UPI_ID.isEmpty()) {
                alert(Alert.AlertType.ERROR, "Set EBS_PAYMENT_UPI_ID before generating a UPI payment QR code.");
                return;
            }
            try {
                String paymentUri = "upi://pay?pa=" + URLEncoder.encode(PAYMENT_UPI_ID, StandardCharsets.UTF_8)
                        + "&pn=" + URLEncoder.encode("Electricity Billing System", StandardCharsets.UTF_8)
                        + "&am=" + currentTotal[0]
                        + "&cu=INR"
                        + "&tn=" + URLEncoder.encode("Electricity bill " + cbMonth.getValue() + " " + meterNo, StandardCharsets.UTF_8);
                qrImage.setImage(createUpiQr(paymentUri));
                lblPayAmount.setText("Amount to pay: ₹" + currentTotal[0]);
                lblPaymentHint.setText("Select PhonePe, Paytm or Google Pay, then scan this QR code.");
                paymentPanel.setVisible(true);
                paymentPanel.setManaged(true);
            } catch (WriterException ex) {
                alert(Alert.AlertType.ERROR, "Could not generate the UPI QR code: " + ex.getMessage());
            }
        });

        btnConfirmPayment.setOnAction(e -> {
            if (selectedPaymentMethod[0] == null || currentTotal[0] < 0
                    || "Paid".equalsIgnoreCase(currentStatus[0])) {
                return;
            }
            String updateSql = "update bill set status = 'Paid' where meter_no = ? and month = ? and status <> 'Paid'";
            try (database db = new database();
                 PreparedStatement update = db.c.prepareStatement(updateSql)) {
                update.setString(1, meterNo);
                update.setString(2, cbMonth.getValue());
                if (update.executeUpdate() == 0) {
                    alert(Alert.AlertType.ERROR, "No unpaid bill was updated. Refresh and check its status.");
                    loadBillInfo.run();
                    return;
                }
                receiptPaymentMethod[0] = selectedPaymentMethod[0];
                alert(Alert.AlertType.INFORMATION, "Payment marked as paid.");
                loadBillInfo.run();
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, ex.getMessage());
            }
        });

        btnPrintBill.setOnAction(e -> {
            try {
                printPaidBill(customerNameForMeter(meterNo), meterNo, cbMonth.getValue(),
                        currentUnits[0], currentTotal[0], receiptPaymentMethod[0]);
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, "Could not load customer name: " + ex.getMessage());
            }
        });
        btnDownloadBill.setOnAction(e -> {
            try {
                downloadPaidBill(customerNameForMeter(meterNo), meterNo, cbMonth.getValue(),
                        currentUnits[0], currentTotal[0], receiptPaymentMethod[0]);
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, "Could not load customer name: " + ex.getMessage());
            }
        });

        cbMonth.setOnAction(e -> {
            receiptPaymentMethod[0] = "UPI";
            loadBillInfo.run();
        });
        loadBillInfo.run();

        card.getChildren().addAll(title, new Label("Meter No: " + meterNo),
                new Label("Month"), cbMonth, lblUnits, lblTotal, lblStatus, btnPay, paymentPanel, receiptPanel);
        return card;
    }

    private Button paymentMethodButton(String method, String logoText, String logoStyleClass) {
        Label logo = new Label(logoText);
        logo.getStyleClass().addAll("payment-logo", logoStyleClass);
        Label name = new Label(method);
        name.getStyleClass().add("payment-method-name");
        VBox graphic = new VBox(6, logo, name);
        graphic.setAlignment(Pos.CENTER);

        Button button = new Button();
        button.setGraphic(graphic);
        button.setAccessibleText(method);
        button.getStyleClass().add("payment-method-btn");
        button.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(button, Priority.ALWAYS);
        return button;
    }

    private String customerNameForMeter(String meterNo) throws Exception {
        String querySql = "select name from new_customer where meter_no = ?";
        try (database db = new database();
             PreparedStatement query = db.c.prepareStatement(querySql)) {
            query.setString(1, meterNo);
            try (ResultSet rs = query.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("Customer record was not found.");
                }
                String name = rs.getString("name");
                if (name == null || name.isBlank()) {
                    throw new IllegalStateException("Customer name is missing.");
                }
                return name;
            }
        }
    }

    private void printPaidBill(String customerName, String meterNo, String month, int units,
                              int total, String paymentMethod) {
        PrinterJob printerJob = PrinterJob.createPrinterJob();
        if (printerJob == null) {
            alert(Alert.AlertType.ERROR, "No printer is available.");
            return;
        }
        if (!printerJob.showPrintDialog(primaryStage)) {
            printerJob.cancelJob();
            return;
        }

        VBox receipt = createBillReceipt(customerName, meterNo, month, units, total, paymentMethod);
        Scene receiptScene = new Scene(receipt, 520, 620);
        var css = getClass().getResource("/css/style.css");
        if (css != null) {
            receiptScene.getStylesheets().add(css.toExternalForm());
        }
        receipt.applyCss();
        receipt.layout();

        if (!printerJob.printPage(receipt)) {
            printerJob.cancelJob();
            alert(Alert.AlertType.ERROR, "Could not print the bill.");
            return;
        }
        if (printerJob.endJob()) {
            alert(Alert.AlertType.INFORMATION, "Bill sent to the printer.");
        } else {
            alert(Alert.AlertType.ERROR, "The printer could not finish printing the bill.");
        }
    }

    private void downloadPaidBill(String customerName, String meterNo, String month, int units,
                                  int total, String paymentMethod) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Download paid bill");
        fileChooser.setInitialFileName("bill-" + meterNo.replaceAll("[^A-Za-z0-9._-]", "_")
                + "-" + month.toLowerCase() + ".html");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("HTML bill receipt", "*.html"));
        Path downloadsFolder = Path.of(System.getProperty("user.home"), "Downloads");
        if (Files.isDirectory(downloadsFolder)) {
            fileChooser.setInitialDirectory(downloadsFolder.toFile());
        }

        var selectedFile = fileChooser.showSaveDialog(primaryStage);
        if (selectedFile == null) {
            return;
        }
        Path outputPath = selectedFile.toPath();
        if (!outputPath.getFileName().toString().toLowerCase().endsWith(".html")) {
            outputPath = outputPath.resolveSibling(outputPath.getFileName() + ".html");
        }
        try {
            Files.writeString(outputPath,
                    createBillReceiptHtml(customerName, meterNo, month, units, total, paymentMethod),
                    StandardCharsets.UTF_8);
            alert(Alert.AlertType.INFORMATION, "Bill downloaded to:\n" + outputPath.toAbsolutePath());
        } catch (Exception ex) {
            alert(Alert.AlertType.ERROR, "Could not save the bill: " + ex.getMessage());
        }
    }

    private VBox createBillReceipt(String customerName, String meterNo, String month, int units,
                                   int total, String paymentMethod) {
        Label brand = new Label("ELECTRICITY BILLING");
        brand.getStyleClass().add("receipt-brand");
        Label heading = new Label("PAYMENT RECEIPT");
        heading.getStyleClass().add("receipt-heading");
        Label paid = new Label("PAID");
        paid.getStyleClass().add("receipt-paid-badge");
        VBox header = new VBox(8, brand, heading, paid);
        header.setAlignment(Pos.CENTER);

        VBox details = new VBox(10,
                receiptDetail("Customer Name", customerName),
                receiptDetail("Meter Number", meterNo),
                receiptDetail("Billing Month", month),
                receiptDetail("Units Consumed", String.valueOf(units)),
                receiptDetail("Payment Method", paymentMethod),
                receiptDetail("Paid On", LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))));
        Label amountLabel = new Label("TOTAL PAID");
        amountLabel.getStyleClass().add("receipt-amount-label");
        Label amount = new Label("₹" + total);
        amount.getStyleClass().add("receipt-amount");
        VBox amountBox = new VBox(6, amountLabel, amount);
        amountBox.getStyleClass().add("receipt-total");
        amountBox.setAlignment(Pos.CENTER);

        VBox receipt = new VBox(18, header, details, amountBox);
        receipt.getStyleClass().add("receipt-card");
        receipt.setAlignment(Pos.TOP_CENTER);
        receipt.setPrefWidth(520);
        receipt.setMinWidth(520);
        receipt.setMaxWidth(520);
        return receipt;
    }

    private HBox receiptDetail(String labelText, String valueText) {
        Label label = new Label(labelText);
        label.getStyleClass().add("receipt-detail-label");
        Label value = new Label(valueText);
        value.getStyleClass().add("receipt-detail-value");
        value.setWrapText(true);
        HBox.setHgrow(value, Priority.ALWAYS);
        HBox row = new HBox(12, label, value);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private String createBillReceiptHtml(String customerName, String meterNo, String month, int units,
                                         int total, String paymentMethod) {
        String paidOn = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"));
        return "<!doctype html><html lang=\"en\"><head><meta charset=\"UTF-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                + "<title>Paid Electricity Bill</title><style>"
                + "@page{size:A4;margin:18mm}*{box-sizing:border-box}"
                + "body{margin:0;padding:36px;background:#eef3f8;color:#18263c;"
                + "font-family:Segoe UI,Arial,sans-serif}.receipt{max-width:680px;margin:0 auto;"
                + "overflow:hidden;background:#fff;border:1px solid #d8e1eb;border-radius:20px;"
                + "box-shadow:0 18px 48px #13223824}.header{padding:34px;text-align:center;"
                + "color:#fff;background:linear-gradient(135deg,#102b52,#176b87)}"
                + ".brand{font-size:13px;font-weight:700;letter-spacing:3px;color:#8ce2e7}"
                + "h1{margin:12px 0;font-size:28px;letter-spacing:1px}.badge{display:inline-block;"
                + "padding:7px 18px;border-radius:20px;background:#d9f6e8;color:#087446;"
                + "font-weight:800;letter-spacing:1px}.details{padding:30px 38px}"
                + ".row{display:flex;justify-content:space-between;gap:20px;padding:13px 0;"
                + "border-bottom:1px solid #e8edf3}.key{color:#697b91}.value{font-weight:700;"
                + "text-align:right}.total{margin:0 38px 34px;padding:22px;text-align:center;"
                + "border:1px solid #f1d18a;border-radius:14px;background:linear-gradient(135deg,#fff8e8,#fff);}"
                + ".total small{display:block;color:#866321;font-weight:800;letter-spacing:2px}"
                + ".amount{display:block;margin-top:8px;color:#12345b;font-size:34px;font-weight:800}"
                + ".footer{padding:18px;text-align:center;color:#718096;background:#f7f9fc;font-size:12px}"
                + "@media print{body{padding:0;background:#fff}.receipt{box-shadow:none;border-radius:0}}"
                + "</style></head><body><main class=\"receipt\"><header class=\"header\">"
                + "<div class=\"brand\">ELECTRICITY BILLING SYSTEM</div><h1>Payment Receipt</h1>"
                + "<span class=\"badge\">PAID</span></header><section class=\"details\">"
                + htmlReceiptRow("Customer Name", customerName)
                + htmlReceiptRow("Meter Number", meterNo)
                + htmlReceiptRow("Billing Month", month)
                + htmlReceiptRow("Units Consumed", String.valueOf(units))
                + htmlReceiptRow("Payment Method", paymentMethod)
                + htmlReceiptRow("Paid On", paidOn)
                + "</section><section class=\"total\"><small>TOTAL PAID</small><span class=\"amount\">₹"
                + total + "</span></section><footer class=\"footer\">Thank you for your payment.</footer>"
                + "</main></body></html>";
    }

    private String htmlReceiptRow(String label, String value) {
        return "<div class=\"row\"><span class=\"key\">" + escapeHtml(label) + "</span><span class=\"value\">"
                + escapeHtml(value) + "</span></div>";
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private WritableImage createUpiQr(String paymentUri) throws WriterException {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 2);
        BitMatrix matrix = new QRCodeWriter().encode(paymentUri, BarcodeFormat.QR_CODE, 240, 240, hints);
        WritableImage image = new WritableImage(matrix.getWidth(), matrix.getHeight());
        PixelWriter pixelWriter = image.getPixelWriter();
        for (int y = 0; y < matrix.getHeight(); y++) {
            for (int x = 0; x < matrix.getWidth(); x++) {
                pixelWriter.setColor(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
            }
        }
        return image;
    }

    private TableColumn<ObservableList<String>, String> billColumn(
            String title, int index, double width) {
        TableColumn<ObservableList<String>, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setMinWidth(width);
        column.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().get(index)));
        return column;
    }

    private TableCell<ObservableList<String>, String> centeredBillCell(boolean currency) {
        return new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                if (empty || value == null) {
                    setText(null);
                } else if (currency) {
                    setText("\u20B9" + value);
                } else {
                    setText(value);
                }
                setAlignment(Pos.CENTER);
            }
        };
    }

    private VBox billDetailsPane(String meterNo) {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-card");
        card.setMaxWidth(820);
        Label title = new Label("Bill Details");
        title.getStyleClass().add("section-title");

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        Label meterLabel = new Label("Meter No.");
        meterLabel.getStyleClass().add("muted-label");
        Label meterValue = new Label(meterNo);
        meterValue.getStyleClass().add("bill-meter-value");
        header.getChildren().addAll(meterLabel, meterValue);

        TableView<ObservableList<String>> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPrefHeight(360);
        table.setPlaceholder(new Label("No bill records found"));

        TableColumn<ObservableList<String>, String> monthCol = billColumn("Billing Month", 0, 170);
        TableColumn<ObservableList<String>, String> unitsCol = billColumn("Units Used", 1, 130);
        TableColumn<ObservableList<String>, String> amountCol = billColumn("Total Bill", 2, 150);
        TableColumn<ObservableList<String>, String> statusCol = billColumn("Payment Status", 3, 170);

        unitsCol.setCellFactory(column -> centeredBillCell(false));
        amountCol.setCellFactory(column -> centeredBillCell(true));
        statusCol.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                getStyleClass().removeAll("bill-status-paid", "bill-status-unpaid");
                if (empty || value == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label badge = new Label(value);
                    badge.getStyleClass().add("status-badge");
                    if ("Paid".equalsIgnoreCase(value)) {
                        badge.getStyleClass().add("bill-status-paid");
                    } else {
                        badge.getStyleClass().add("bill-status-unpaid");
                    }
                    setGraphic(badge);
                    setText(null);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        table.getColumns().addAll(monthCol, unitsCol, amountCol, statusCol);

        ObservableList<ObservableList<String>> rows = FXCollections.observableArrayList();
        String[] cols = {"month", "units", "total_bill", "status"};
        try (database db = new database();
             PreparedStatement query = db.c.prepareStatement(
                     "select month, units, total_bill, status from bill where meter_no = ? order by month")) {
            query.setString(1, meterNo);
            try (ResultSet rs = query.executeQuery()) {
                while (rs.next()) {
                    ObservableList<String> row = FXCollections.observableArrayList();
                    for (String c : cols) {
                        row.add(rs.getString(c));
                    }
                    rows.add(row);
                }
            }
        } catch (Exception ex) {
            alert(Alert.AlertType.ERROR, ex.getMessage());
        }
        table.setItems(rows);
        Label recordCount = new Label(rows.size() + (rows.size() == 1 ? " bill record" : " bill records"));
        recordCount.getStyleClass().add("muted-label");
        card.getChildren().addAll(title, header, table, recordCount);
        return card;
    }

    private VBox generateBillPane(String meterNo) {
        VBox card = new VBox(12);
        card.getStyleClass().add("surface-card");
        card.setMaxWidth(720);
        card.setAlignment(Pos.TOP_CENTER);
        Label title = new Label("Generate Bill");
        title.getStyleClass().add("section-title");
        title.setMaxWidth(Double.MAX_VALUE);
        title.setAlignment(Pos.CENTER);

        ComboBox<String> cbMonth = new ComboBox<>(FXCollections.observableArrayList(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
        ));
        cbMonth.setValue("January");
        cbMonth.setPrefWidth(210);

        Label area = new Label("Select a month and generate your bill.");
        area.setWrapText(true);
        area.setAlignment(Pos.CENTER);
        area.setTextAlignment(TextAlignment.CENTER);
        area.setMinHeight(360);
        area.setMaxWidth(Double.MAX_VALUE);
        area.getStyleClass().add("bill-preview");

        Button btnGen = new Button("Generate Bill");
        btnGen.getStyleClass().add("gold-btn");
        btnGen.setOnAction(e -> {
            String month = cbMonth.getValue();
            StringBuilder sb = new StringBuilder();
            try {
                database db = new database();
                ResultSet rs = db.s.executeQuery("select * from new_customer where meter_no = '" + meterNo + "'");
                if (rs.next()) {
                    sb.append("Customer Name: ").append(rs.getString("name")).append("\n");
                    sb.append("Meter Number:  ").append(rs.getString("meter_no")).append("\n");
                    sb.append("Address:       ").append(rs.getString("address")).append("\n");
                    sb.append("City:          ").append(rs.getString("city")).append("\n");
                    sb.append("State:         ").append(rs.getString("state")).append("\n");
                    sb.append("Email:         ").append(rs.getString("email")).append("\n");
                    sb.append("Phone No:      ").append(rs.getString("phone_no")).append("\n\n");
                }
                ResultSet rsTax = db.s.executeQuery("select * from tax");
                if (rsTax.next()) {
                    sb.append("Cost Per Unit:      ").append(rsTax.getString("cost_per_unit")).append("\n");
                    sb.append("Meter Rent:         ").append(rsTax.getString("meter_rent")).append("\n");
                    sb.append("Service Charge:     ").append(rsTax.getString("service_charge")).append("\n");
                    sb.append("Service Tax:        ").append(rsTax.getString("service_tax")).append("\n");
                    sb.append("Swachh Bharat Cess: ").append(rsTax.getString("swachh_bharat_cess")).append("\n");
                    sb.append("Fixed Tax:          ").append(rsTax.getString("fixed_tax")).append("\n\n");
                }
                ResultSet rsBill = db.s.executeQuery("select * from bill where meter_no = '" + meterNo + "' and month = '" + month + "'");
                if (rsBill.next()) {
                    int units = Integer.parseInt(rsBill.getString("units"));
                    int totalBill = units * 105;
                    String billMonth = rsBill.getString("month");
                    String status = rsBill.getString("status");
                    rsBill.close();
                    db.s.executeUpdate("update bill set total_bill = '" + totalBill + "' where meter_no = '" + meterNo + "' and month = '" + month + "'");
                    sb.append("Current Month: ").append(billMonth).append("\n");
                    sb.append("Units:         ").append(units).append("\n");
                    sb.append("Total Bill:    ").append(totalBill).append("\n");
                    sb.append("Status:        ").append(status).append("\n");
                } else {
                    sb.append("No bill found for ").append(month).append(".\n");
                }
                area.setText(sb.toString());
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, ex.getMessage());
            }
        });

        HBox controls = new HBox(12, cbMonth, btnGen);
        controls.setAlignment(Pos.CENTER);
        card.getChildren().addAll(title, controls, area);
        return card;
        
    }

    private void addGridRow(GridPane grid, int row, String l1, Control c1, String l2, Control c2) {
        VBox b1 = new VBox(4, new Label(l1), c1);
        VBox b2 = new VBox(4, new Label(l2), c2);
        grid.add(b1, 0, row);
        grid.add(b2, 1, row);
    }

    private void alert(Alert.AlertType type, String msg) {
        Alert a = new Alert(type, msg, ButtonType.OK);
        a.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}