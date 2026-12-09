package com.esports.manager.controller;

import com.esports.manager.config.AppContext;
import com.esports.manager.model.Team;
import com.esports.manager.service.TeamService;
import com.esports.manager.util.DialogHelper;
import com.esports.manager.util.ContextMenuStyler;
import com.esports.manager.util.ColorPickerStyler;
import com.esports.manager.util.I18n;
import com.esports.manager.util.ToastManager;
import com.esports.manager.util.ViewNavigator;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.paint.Color;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public class TeamController {

    @FXML private TextField txtSearch;
    @FXML private ComboBox<String> cbRegionFilter;
    @FXML private Label lblResultCount;
    @FXML private TableView<Team> teamTable;

    @FXML private TableColumn<Team, String> colId;
    @FXML private TableColumn<Team, String> colTag;
    @FXML private TableColumn<Team, String> colName;
    @FXML private TableColumn<Team, String> colRegion;
    @FXML private TableColumn<Team, String> colCoach;
    @FXML private TableColumn<Team, String> colRoster;
    @FXML private TableColumn<Team, String> colEmail;
    @FXML private TableColumn<Team, String> colGame;

    private final AppContext ctx = AppContext.getInstance();
    private FilteredList<Team> filteredData;

    @FXML
    public void initialize() {
        setupFilters();
        setupTableColumns();
        setupRowContextMenu();
        bindData();
    }

    private void setupFilters() {
        cbRegionFilter.setItems(FXCollections.observableArrayList(
                com.esports.manager.util.I18n.get("filter.all_regions"), "Vietnam", "SEA", "Korea", "China", "International"
        ));
        cbRegionFilter.getSelectionModel().selectFirst();

        txtSearch.textProperty().addListener((obs, o, n) -> applyFilters());
        cbRegionFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
    }

    private void setupTableColumns() {
        colId.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getId()));
        colGame.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getGameTitle()));

        colTag.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTag()));
        colTag.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String tag, boolean empty) {
                super.updateItem(tag, empty);
                if (empty || tag == null) {
                    setGraphic(null);
                } else {
                    Team team = getTableView().getItems().get(getIndex());
                    String bg = team.getAccentColor() != null ? team.getAccentColor() : "#7C5CFC";
                    Label pill = new Label(tag);
                    pill.setMinWidth(48);
                    pill.setAlignment(Pos.CENTER);
                    pill.setStyle("-fx-background-color: " + bg + "; -fx-text-fill: #0B0E14; " +
                            "-fx-font-weight: bold; -fx-font-size: 11px; -fx-padding: 3 8; -fx-background-radius: 6px;");
                    setGraphic(pill);
                }
            }
        });

        colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        colName.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String name, boolean empty) {
                super.updateItem(name, empty);
                if (empty || name == null) {
                    setText(null);
                } else {
                    setText(name);
                    setStyle("-fx-font-weight: bold; -fx-text-fill: #F8FAFC;");
                }
            }
        });

        colRegion.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRegion()));
        colCoach.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCoach() != null && !d.getValue().getCoach().isBlank() ? d.getValue().getCoach() : "-"
        ));

        colRoster.setCellValueFactory(d -> {
            int count = ctx.getTeamService().getRoster(d.getValue().getId()).size();
            return new SimpleStringProperty(String.format(I18n.get("team.roster_count"), count));
        });
        colRoster.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: #00D4FF; -fx-font-weight: 600;");
                }
            }
        });

        colEmail.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getContactEmail()));

    }

    private void setupRowContextMenu() {
        MenuItem miRoster = new MenuItem(I18n.get("team.tooltip.roster"));
        MenuItem miEdit = new MenuItem(I18n.get("team.tooltip.edit"));
        MenuItem miDelete = new MenuItem(I18n.get("team.tooltip.delete"));

        ContextMenu rowMenu = new ContextMenu(miRoster, new SeparatorMenuItem(), miEdit, miDelete);
        ContextMenuStyler.apply(rowMenu);

        miRoster.setOnAction(e -> {
            Team team = teamTable.getSelectionModel().getSelectedItem();
            if (team != null) {
                ViewNavigator.<PlayerController>navigate(
                        "PlayerView.fxml",
                        String.format(I18n.get("team.roster_header"), team.getName()),
                        ctrl -> ctrl.filterByTeam(team.getId())
                );
            }
        });

        miEdit.setOnAction(e -> {
            Team team = teamTable.getSelectionModel().getSelectedItem();
            if (team != null) showTeamFormDialog(team);
        });

        miDelete.setOnAction(e -> {
            Team team = teamTable.getSelectionModel().getSelectedItem();
            if (team != null) handleDeleteTeam(team);
        });

        teamTable.setRowFactory(tv -> {
            TableRow<Team> row = new TableRow<>();
            row.setOnContextMenuRequested(event -> {
                if (!row.isEmpty()) {
                    rowMenu.show(row, event.getScreenX(), event.getScreenY());
                }
            });
            row.setOnMouseClicked(event -> {
                if (event.isPrimaryButtonDown() && !event.isShiftDown() && !event.isControlDown()) {
                    rowMenu.hide();
                }
            });
            return row;
        });

        teamTable.setOnMouseClicked(event -> {
            if (event.isPrimaryButtonDown()) {
                rowMenu.hide();
            }
        });
    }

    private void bindData() {
        filteredData = new FilteredList<>(ctx.getTeamService().getAll(), p -> true);
        SortedList<Team> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(teamTable.comparatorProperty());
        teamTable.setItems(sortedData);
        updateCountLabel();
    }

    private void applyFilters() {
        String keyword = txtSearch.getText() == null ? "" : txtSearch.getText().trim().toLowerCase();
        String region = cbRegionFilter.getValue();

        filteredData.setPredicate(t -> {
            boolean matchKeyword = keyword.isEmpty()
                    || t.getName().toLowerCase().contains(keyword)
                    || t.getTag().toLowerCase().contains(keyword)
                    || t.getId().toLowerCase().contains(keyword)
                    || (t.getGameTitle() != null && t.getGameTitle().toLowerCase().contains(keyword))
                    || (t.getCoach() != null && t.getCoach().toLowerCase().contains(keyword));

            boolean matchRegion = region == null
                    || I18n.get("filter.all_regions").equals(region)
                    || (t.getRegion() != null && t.getRegion().equalsIgnoreCase(region));

            return matchKeyword && matchRegion;
        });

        updateCountLabel();
    }

    private void updateCountLabel() {
        lblResultCount.setText(com.esports.manager.util.I18n.get("team.count_format", filteredData.size()));
    }

    @FXML
    public void handleResetFilters() {
        txtSearch.clear();
        cbRegionFilter.getSelectionModel().selectFirst();
    }

    @FXML
    public void handleCreateTeam() {
        showTeamFormDialog(null);
    }

    private void handleDeleteTeam(Team team) {
        if (!ctx.getSettings().isConfirmBeforeDelete() || DialogHelper.confirmDelete(
                I18n.get("team.delete.title"),
                String.format(I18n.get("team.delete.message"), team.getName(), team.getTag()))) {
            try {
                if (ctx.getTeamService().delete(team.getId())) {
                    teamTable.refresh();
                    updateCountLabel();
                    ToastManager.showSuccess(String.format(I18n.get("team.toast.deleted"), team.getName()));
                } else {
                    ToastManager.showError(I18n.get("team.toast.delete_error"));
                }
            } catch (RuntimeException ex) {
                ToastManager.showOperationError("Xóa đội tuyển không thành công", ex);
            }
        }
    }

    private void showTeamFormDialog(Team existing) {
        boolean isEdit = existing != null;
        Dialog<Team> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? I18n.get("team.dialog.edit_title") : I18n.get("team.dialog.create_title"));
        dialog.setHeaderText(isEdit ? I18n.get("team.dialog.edit_header") + existing.getName() : I18n.get("team.dialog.create_header"));
        DialogHelper.applyDarkTheme(dialog.getDialogPane());

        ButtonType btnSave = new ButtonType(isEdit ? I18n.get("team.dialog.save_edit") : I18n.get("team.dialog.save_create"), ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnSave, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);
        grid.setPadding(new Insets(18));

        TextField txtName = new TextField(isEdit ? existing.getName() : "");
        txtName.setPromptText(I18n.get("team.dialog.name_prompt"));
        txtName.setPrefWidth(290);

        TextField txtTag = new TextField(isEdit ? existing.getTag() : "");
        txtTag.setPromptText(I18n.get("team.dialog.tag_prompt"));

        ComboBox<String> cbRegion = new ComboBox<>(FXCollections.observableArrayList(
                "Vietnam", "SEA", "Korea", "China", "North America", "Europe", "International"
        ));
        cbRegion.setEditable(true);
        cbRegion.setValue(isEdit ? existing.getRegion() : "Vietnam");
        cbRegion.setMaxWidth(Double.MAX_VALUE);

        ComboBox<String> cbGame = new ComboBox<>(FXCollections.observableArrayList(
                "League of Legends", "VALORANT", "CS:GO", "Dota 2", "FC Online", "PUBG"
        ));
        cbGame.setEditable(true);
        cbGame.setValue(isEdit ? existing.getGameTitle() : "League of Legends");
        cbGame.setMaxWidth(Double.MAX_VALUE);

        TextField txtCoach = new TextField(isEdit ? existing.getCoach() : "");
        txtCoach.setPromptText(I18n.get("team.dialog.coach_prompt"));

        TextField txtEmail = new TextField(isEdit ? existing.getContactEmail() : "");
        txtEmail.setPromptText("manager@team.gg");

        Label lblFormError = new Label();
        lblFormError.setWrapText(true);
        lblFormError.setVisible(false);
        lblFormError.setManaged(false);
        lblFormError.setStyle("-fx-text-fill: #F87171; -fx-font-size: 12px;");
        txtEmail.textProperty().addListener((obs, oldValue, newValue) -> {
            lblFormError.setText("");
            lblFormError.setVisible(false);
            lblFormError.setManaged(false);
        });

        Color initialColor = Color.web("#7C5CFC");
        if (isEdit && existing.getAccentColor() != null) {
            try {
                initialColor = Color.web(existing.getAccentColor());
            } catch (Exception ignored) {}
        }
        ColorPicker colorPicker = new ColorPicker(initialColor);
        ColorPickerStyler.apply(colorPicker);
        colorPicker.setMaxWidth(Double.MAX_VALUE);
        Button btnRandomColor = new Button(I18n.get("team.dialog.random_color"));
        btnRandomColor.getStyleClass().add("btn-secondary");
        btnRandomColor.setOnAction(event -> {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            colorPicker.setValue(Color.hsb(
                    random.nextDouble(360),
                    random.nextDouble(0.65, 0.91),
                    random.nextDouble(0.72, 0.96)
            ));
        });
        HBox colorPickerRow = new HBox(8, colorPicker, btnRandomColor);
        colorPickerRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(colorPicker, Priority.ALWAYS);

        grid.add(new Label(I18n.get("team.dialog.lbl_name")), 0, 0);
        grid.add(txtName, 1, 0);
        grid.add(new Label(I18n.get("team.dialog.lbl_tag")), 0, 1);
        grid.add(txtTag, 1, 1);
        grid.add(new Label("Tựa game *"), 0, 2);
        grid.add(cbGame, 1, 2);
        grid.add(new Label(I18n.get("team.dialog.lbl_region")), 0, 3);
        grid.add(cbRegion, 1, 3);
        grid.add(new Label(I18n.get("team.dialog.lbl_coach")), 0, 4);
        grid.add(txtCoach, 1, 4);
        grid.add(new Label(I18n.get("team.dialog.lbl_email")), 0, 5);
        grid.add(txtEmail, 1, 5);
        grid.add(new Label(I18n.get("team.dialog.lbl_color")), 0, 6);
        grid.add(colorPickerRow, 1, 6);
        grid.add(lblFormError, 0, 7, 2, 1);

        dialog.getDialogPane().setContent(grid);

        Button saveBtn = (Button) dialog.getDialogPane().lookupButton(btnSave);
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.addEventFilter(ActionEvent.ACTION, ev -> {
            if (txtName.getText().trim().isEmpty() || txtTag.getText().trim().isEmpty()) {
                lblFormError.setText(I18n.get("team.dialog.validation_error"));
                lblFormError.setManaged(true);
                lblFormError.setVisible(true);
                ev.consume();
                return;
            }
            if (txtTag.getText().trim().length() > 6) {
                lblFormError.setText(I18n.get("team.dialog.tag_error"));
                lblFormError.setManaged(true);
                lblFormError.setVisible(true);
                ev.consume();
                return;
            }
            String contactEmail = txtEmail.getText() == null ? "" : txtEmail.getText().trim();
            if (!TeamService.isValidContactEmail(contactEmail)) {
                String messageKey = contactEmail.isEmpty()
                        ? "team.dialog.email_required"
                        : "team.dialog.email_invalid";
                lblFormError.setText(I18n.get(messageKey));
                lblFormError.setManaged(true);
                lblFormError.setVisible(true);
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn == btnSave) {
                Team target = isEdit ? existing : new Team();
                target.setName(txtName.getText().trim());
                target.setTag(txtTag.getText().trim().toUpperCase());
                target.setGameTitle(cbGame.getValue() == null ? "" : cbGame.getValue().trim());
                target.setRegion(cbRegion.getValue() != null ? cbRegion.getValue().trim() : "Vietnam");
                target.setCoach(txtCoach.getText().trim());
                target.setContactEmail(txtEmail.getText().trim());
                target.setAccentColor(toHex(colorPicker.getValue()));
                return target;
            }
            return null;
        });

        Optional<Team> res = dialog.showAndWait();
        res.ifPresent(team -> {
            try {
                ctx.getTeamService().save(team, !isEdit);
                teamTable.refresh();
                updateCountLabel();
                String msgKey = isEdit ? "team.toast.updated" : "team.toast.created";
                ToastManager.showSuccess(String.format(I18n.get(msgKey), team.getName()));
            } catch (RuntimeException ex) {
                ToastManager.showOperationError("Lưu đội tuyển không thành công", ex);
            }
        });
    }

    private String toHex(Color c) {
        return String.format("#%02X%02X%02X",
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255));
    }
}
