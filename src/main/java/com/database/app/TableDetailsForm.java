package com.database.app;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.net.URL;
import java.net.URLClassLoader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.Driver;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class TableDetailsForm extends JFrame {

    private JTextField classNameField;
    private JTextField nameField;
    private JTextField typeField;
    private JComboBox<String> constraintComboBox;
    private List<FieldInfo> currentFields;
    private List<TableInfo> allTables;
    private JTable fieldsTable;
    private DefaultTableModel tableModel;
    private static final String HTEMPLATE_PATH = "HTemplate/src/main/java/com/htemplate/model/";
    private static final String DB_DETAILS_PATH = "dbdetails.txt";

    private String dbUrl;
    private String dbUsername;
    private String dbPassword;
    private String dbDriver;
    private String jdbcDriverPath;

    public TableDetailsForm() {
        setTitle("Table Details");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 600);
        setLocationRelativeTo(null);
        currentFields = new ArrayList<>();
        allTables = new ArrayList<>();

        loadDatabaseDetails();
        initComponents();
    }

    private static class FieldInfo {
        String name;
        String type;
        String constraint;

        FieldInfo(String name, String type, String constraint) {
            this.name = name;
            this.type = type;
            this.constraint = constraint;
        }
    }

    private static class TableInfo {
        String tableName;
        List<FieldInfo> fields;

        TableInfo(String tableName, List<FieldInfo> fields) {
            this.tableName = tableName;
            this.fields = new ArrayList<>(fields);
        }
    }

    private void initComponents() {
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new GridBagLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;

        JLabel titleLabel = new JLabel("Enter Table Details");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        mainPanel.add(titleLabel, gbc);

        JLabel classNameLabel = new JLabel("Table Name:");
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(classNameLabel, gbc);

        classNameField = new JTextField(20);
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(classNameField, gbc);

        JLabel nameLabel = new JLabel("Field Name:");
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(nameLabel, gbc);

        nameField = new JTextField(20);
        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(nameField, gbc);

        JLabel typeLabel = new JLabel("Field Type:");
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(typeLabel, gbc);

        JPanel typePanel = new JPanel(new BorderLayout(5, 0));
        typeField = new JTextField(20);
        typePanel.add(typeField, BorderLayout.CENTER);

        JLabel javaTypesLabel = new JLabel("Use Java Types");
        javaTypesLabel.setFont(new Font("Arial", Font.ITALIC, 10));
        javaTypesLabel.setForeground(Color.GRAY);
        typePanel.add(javaTypesLabel, BorderLayout.EAST);

        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(typePanel, gbc);

        JLabel constraintLabel = new JLabel("Constraint:");
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(constraintLabel, gbc);

        String[] constraints = {"None", "Not Null", "Primary Key", "Unique", "Foreign Key", "Check", "Default"};
        constraintComboBox = new JComboBox<>(constraints);
        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(constraintComboBox, gbc);

        JPanel fieldButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        JButton addFieldButton = new JButton("Add Field");
        addFieldButton.addActionListener(e -> addField());
        fieldButtonPanel.add(addFieldButton);

        JButton removeFieldButton = new JButton("Remove Selected");
        removeFieldButton.addActionListener(e -> removeField());
        fieldButtonPanel.add(removeFieldButton);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(10, 10, 10, 10);
        mainPanel.add(fieldButtonPanel, gbc);

        JLabel fieldsLabel = new JLabel("Added Fields:");
        fieldsLabel.setFont(new Font("Arial", Font.BOLD, 12));
        gbc.gridx = 0;
        gbc.gridy = 6;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(10, 10, 5, 10);
        mainPanel.add(fieldsLabel, gbc);

        String[] columnNames = {"Field Name", "Field Type", "Constraint"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        fieldsTable = new JTable(tableModel);
        fieldsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        fieldsTable.getTableHeader().setReorderingAllowed(false);

        JScrollPane scrollPane = new JScrollPane(fieldsTable);
        scrollPane.setPreferredSize(new Dimension(400, 150));

        gbc.gridx = 0;
        gbc.gridy = 7;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.insets = new Insets(5, 10, 10, 10);
        mainPanel.add(scrollPane, gbc);

        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 0));

        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> goBack());
        buttonPanel.add(backButton);

        JButton saveAndAddButton = new JButton("Create New Table");
        saveAndAddButton.addActionListener(e -> saveAndAddMore());
        buttonPanel.add(saveAndAddButton);

        JButton finishButton = new JButton("Save All Tables");
        finishButton.addActionListener(e -> finish());
        buttonPanel.add(finishButton);

        JButton nextButton = new JButton("Next");
        nextButton.addActionListener(e -> goToTemplateSelection());
        buttonPanel.add(nextButton);

        gbc.gridx = 0;
        gbc.gridy = 8;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0;
        gbc.weighty = 0;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(10, 10, 10, 10);
        mainPanel.add(buttonPanel, gbc);

        add(mainPanel);
    }

    private void addField() {
        String name = nameField.getText().trim();
        String type = typeField.getText().trim();
        String constraint = (String) constraintComboBox.getSelectedItem();

        if (name.isEmpty() || type.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Please fill in field name and type!",
                "Validation Error",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        currentFields.add(new FieldInfo(name, type, constraint));

        tableModel.addRow(new Object[]{name, type, constraint});

        nameField.setText("");
        typeField.setText("");
        constraintComboBox.setSelectedIndex(0);
        nameField.requestFocus();
    }

    private void removeField() {
        int selectedRow = fieldsTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this,
                "Please select a field to remove!",
                "No Selection",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to remove this field?",
            "Confirm Removal",
            JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            currentFields.remove(selectedRow);
            tableModel.removeRow(selectedRow);
        }
    }

    private void saveAndAddMore() {
        String className = classNameField.getText().trim();

        if (className.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Please enter a table name!",
                "Validation Error",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (currentFields.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Please add at least one field!",
                "Validation Error",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Validate database details before creating table
        if (!isDatabaseDetailsComplete()) {
            JOptionPane.showMessageDialog(this,
                "Table '" + className + "' is not created.\n" +
                "Database connection details are incomplete in dbdetails.txt.\n" +
                "Please ensure Connection-URL, Username, Password, and JDBC Driver are configured.",
                "Database Configuration Error",
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Save table info
        allTables.add(new TableInfo(className, currentFields));

        // Immediately generate POJO in HTemplate folder
        try {
            generatePOJO(className, currentFields);
            createDatabaseTable(className, currentFields);
            JOptionPane.showMessageDialog(this,
                "Table '" + className + "' created successfully!\n" +
                "POJO generated in HTemplate folder.\n" +
                "Database table created.\n" +
                "Total tables created: " + allTables.size());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                "Error creating POJO for table '" + className + "': " + ex.getMessage() + "\n" +
                "Table info saved, but POJO generation failed.",
                "Error",
                JOptionPane.WARNING_MESSAGE);
        }

        // Clear form for next table
        classNameField.setText("");
        nameField.setText("");
        typeField.setText("");
        constraintComboBox.setSelectedIndex(0);
        currentFields = new ArrayList<>();
        tableModel.setRowCount(0);
        classNameField.requestFocus();
    }

    private void goBack() {
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to go back?\nAny unsaved changes will be lost.",
            "Confirm Back",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            this.dispose();
            SwingUtilities.invokeLater(() -> {
                DatabaseSelectorApp dbSelector = new DatabaseSelectorApp();
                dbSelector.setVisible(true);
            });
        }
    }

    private void goToTemplateSelection() {
        this.dispose();
        SwingUtilities.invokeLater(() -> {
            TemplateSelectionForm templateForm = new TemplateSelectionForm();
            templateForm.setVisible(true);
        });
    }

    private void finish() {
        String className = classNameField.getText().trim();

        // If there's a table in the form that hasn't been saved yet, create it now
        if (!className.isEmpty() && !currentFields.isEmpty()) {
            // Validate database details before creating table
            if (!isDatabaseDetailsComplete()) {
                JOptionPane.showMessageDialog(this,
                    "Table '" + className + "' is not created.\n" +
                    "Database connection details are incomplete in dbdetails.txt.\n" +
                    "Please ensure Connection-URL, Username, Password, and JDBC Driver are configured.",
                    "Database Configuration Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                generatePOJO(className, currentFields);
                createDatabaseTable(className, currentFields);
                allTables.add(new TableInfo(className, currentFields));
                System.out.println("Successfully created final table: " + className);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                    "Error creating final table '" + className + "': " + ex.getMessage(),
                    "Error",
                    JOptionPane.WARNING_MESSAGE);
            }
        }

        if (allTables.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "No tables to save! Please create at least one table.",
                "No Tables",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        // All tables have already been created (POJOs generated when "Create New Table" was clicked)
        JOptionPane.showMessageDialog(this,
            "Success! All " + allTables.size() + " table(s) have been created.\n" +
            "POJOs generated in HTemplate folder.\n" +
            "Database tables created.\n" +
            "You can now proceed to template selection.",
            "All Tables Saved",
            JOptionPane.INFORMATION_MESSAGE);

        this.dispose();

        SwingUtilities.invokeLater(() -> {
            TemplateSelectionForm templateForm = new TemplateSelectionForm();
            templateForm.setVisible(true);
        });
    }

    private void generatePOJO(String className, List<FieldInfo> fields) throws IOException {
        File directory = new File(HTEMPLATE_PATH);
        if (!directory.exists()) {
            directory.mkdirs();
        }

        String fileName = HTEMPLATE_PATH + className + ".java";
        try (FileWriter writer = new FileWriter(fileName)) {
            writer.write("package com.htemplate.model;\n\n");
            writer.write("public class " + className + " {\n\n");

            for (FieldInfo field : fields) {
                writer.write("    private " + field.type + " " + field.name + ";\n");
            }

            writer.write("\n");

            writer.write("    public " + className + "() {\n");
            writer.write("    }\n\n");

            for (FieldInfo field : fields) {
                String capitalizedName = field.name.substring(0, 1).toUpperCase() + field.name.substring(1);

                writer.write("    public " + field.type + " get" + capitalizedName + "() {\n");
                writer.write("        return " + field.name + ";\n");
                writer.write("    }\n\n");

                writer.write("    public void set" + capitalizedName + "(" + field.type + " " + field.name + ") {\n");
                writer.write("        this." + field.name + " = " + field.name + ";\n");
                writer.write("    }\n\n");
            }

            writer.write("}\n");
        }
    }

    private void loadDatabaseDetails() {
        Map<String, String> dbConfig = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(DB_DETAILS_PATH))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains(":")) {
                    String[] parts = line.split(":", 2);
                    if (parts.length == 2) {
                        dbConfig.put(parts[0].trim(), parts[1].trim());
                    }
                }
            }

            dbUrl = dbConfig.getOrDefault("Connection-URL", "");
            dbUsername = dbConfig.getOrDefault("Username", "");
            dbPassword = dbConfig.getOrDefault("Password", "");
            jdbcDriverPath = dbConfig.getOrDefault("JDBC Driver", "");

            if (jdbcDriverPath.isEmpty()) {
                jdbcDriverPath = "./postgresql-42.7.0.jar";
            }

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                "Error reading database configuration: " + e.getMessage(),
                "Database Config Error",
                JOptionPane.WARNING_MESSAGE);
        }
    }

    private boolean isDatabaseDetailsComplete() {
        return dbUrl != null && !dbUrl.isEmpty() &&
               dbUsername != null && !dbUsername.isEmpty() &&
               dbPassword != null &&
               jdbcDriverPath != null && !jdbcDriverPath.isEmpty();
    }

    private Connection getDatabaseConnection() throws SQLException {
        try {
            File driverFile = new File(jdbcDriverPath);

            if (!driverFile.exists()) {
                throw new SQLException("JDBC Driver file not found at: " + jdbcDriverPath);
            }

            URL driverURL = driverFile.toURI().toURL();
            URLClassLoader classLoader = new URLClassLoader(
                new URL[]{driverURL},
                this.getClass().getClassLoader()
            );

            Class<?> driverClass = Class.forName("org.postgresql.Driver", true, classLoader);
            Driver driver = (Driver) driverClass.getDeclaredConstructor().newInstance();
            DriverManager.registerDriver(new DriverShim(driver));

            return DriverManager.getConnection(dbUrl, dbUsername, dbPassword);

        } catch (Exception e) {
            throw new SQLException("Error loading JDBC driver: " + e.getMessage(), e);
        }
    }

    private static class DriverShim implements Driver {
        private Driver driver;

        DriverShim(Driver driver) {
            this.driver = driver;
        }

        @Override
        public Connection connect(String url, java.util.Properties info) throws SQLException {
            return this.driver.connect(url, info);
        }

        @Override
        public boolean acceptsURL(String url) throws SQLException {
            return this.driver.acceptsURL(url);
        }

        @Override
        public java.sql.DriverPropertyInfo[] getPropertyInfo(String url, java.util.Properties info) throws SQLException {
            return this.driver.getPropertyInfo(url, info);
        }

        @Override
        public int getMajorVersion() {
            return this.driver.getMajorVersion();
        }

        @Override
        public int getMinorVersion() {
            return this.driver.getMinorVersion();
        }

        @Override
        public boolean jdbcCompliant() {
            return this.driver.jdbcCompliant();
        }

        @Override
        public java.util.logging.Logger getParentLogger() throws SQLFeatureNotSupportedException {
            try {
                return this.driver.getParentLogger();
            } catch (SQLFeatureNotSupportedException | AbstractMethodError e) {
                return null;
            }
        }
    }

    private void insertFieldToDatabase(String name, String type) {
        if (dbUrl == null || dbUrl.isEmpty()) {
            System.out.println("Database connection details not configured. Skipping database insert.");
            return;
        }

        String insertSQL = "INSERT INTO table_fields (field_name, field_type) VALUES (?, ?)";

        try (Connection conn = getDatabaseConnection();
             PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {

            pstmt.setString(1, name);
            pstmt.setString(2, type);
            pstmt.executeUpdate();

            System.out.println("Field inserted into database: " + name + " (" + type + ")");

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Error inserting field to database: " + e.getMessage(),
                "Database Error",
                JOptionPane.WARNING_MESSAGE);
            e.printStackTrace();
        }
    }

    private void createDatabaseTable(String tableName, List<FieldInfo> fields) {
        if (dbUrl == null || dbUrl.isEmpty()) {
            System.out.println("Database connection details not configured. Skipping table creation.");
            return;
        }

        StringBuilder createTableSQL = new StringBuilder();
        createTableSQL.append("CREATE TABLE IF NOT EXISTS ").append(tableName).append(" (");

        for (int i = 0; i < fields.size(); i++) {
            FieldInfo field = fields.get(i);
            createTableSQL.append("\n    ").append(field.name).append(" ");
            createTableSQL.append(mapJavaTypeToSQLType(field.type));

            if (field.constraint.equals("Primary Key")) {
                createTableSQL.append(" PRIMARY KEY");
            } else if (field.constraint.equals("Not Null")) {
                createTableSQL.append(" NOT NULL");
            } else if (field.constraint.equals("Unique")) {
                createTableSQL.append(" UNIQUE");
            } else if (field.constraint.equals("Foreign Key")) {
                // Foreign Key constraint - would need reference table/column info
                createTableSQL.append(" /* FOREIGN KEY - needs reference configuration */");
            } else if (field.constraint.equals("Check")) {
                // Check constraint - would need condition
                createTableSQL.append(" /* CHECK - needs condition */");
            } else if (field.constraint.equals("Default")) {
                // Default constraint - would need default value
                createTableSQL.append(" /* DEFAULT - needs default value */");
            }
            // "None" constraint doesn't add any SQL constraint

            if (i < fields.size() - 1) {
                createTableSQL.append(",");
            }
        }

        createTableSQL.append("\n)");

        try (Connection conn = getDatabaseConnection();
             Statement stmt = conn.createStatement()) {

            stmt.executeUpdate(createTableSQL.toString());
            System.out.println("Table created successfully: " + tableName);
            System.out.println("SQL: " + createTableSQL.toString());

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this,
                "Error creating database table: " + e.getMessage(),
                "Database Error",
                JOptionPane.WARNING_MESSAGE);
            e.printStackTrace();
        }
    }

    private String mapJavaTypeToSQLType(String javaType) {
        switch (javaType.toLowerCase()) {
            case "int":
            case "integer":
                return "INTEGER";
            case "long":
                return "BIGINT";
            case "short":
                return "SMALLINT";
            case "byte":
                return "SMALLINT";
            case "float":
                return "REAL";
            case "double":
                return "DOUBLE PRECISION";
            case "boolean":
                return "BOOLEAN";
            case "string":
                return "VARCHAR(255)";
            case "date":
                return "DATE";
            case "time":
                return "TIME";
            case "timestamp":
            case "datetime":
                return "TIMESTAMP";
            case "bigdecimal":
            case "decimal":
                return "DECIMAL";
            default:
                return "VARCHAR(255)";
        }
    }
}
