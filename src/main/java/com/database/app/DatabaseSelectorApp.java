package com.database.app;

import javax.swing.*;
import java.awt.*;
import java.io.FileWriter;
import java.io.IOException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class DatabaseSelectorApp extends JFrame {

    private JComboBox<String> dbComboBox;
    private JTextField urlField;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private String jdbcDriverPath = "";

    public DatabaseSelectorApp() {
        setTitle("Database Selection Form");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 500);
        setLocationRelativeTo(null);

        initComponents();
    }

    private void initComponents() {
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new GridBagLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.anchor = GridBagConstraints.WEST;

        JLabel titleLabel = new JLabel("Enter Database Details");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        mainPanel.add(titleLabel, gbc);

        JLabel dbLabel = new JLabel("Choose Database:");
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        mainPanel.add(dbLabel, gbc);

        String[] databases = {"PostgreSQL", "Oracle", "MS-SQL", "MySQL"};
        dbComboBox = new JComboBox<>(databases);
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(dbComboBox, gbc);

        JLabel urlLabel = new JLabel("Connection-URL:");
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(urlLabel, gbc);

        urlField = new JTextField(20);
        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(urlField, gbc);

        JLabel usernameLabel = new JLabel("Username:");
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(usernameLabel, gbc);

        usernameField = new JTextField(20);
        gbc.gridx = 1;
        gbc.gridy = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(usernameField, gbc);

        JLabel passwordLabel = new JLabel("Password:");
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(passwordLabel, gbc);

        passwordField = new JPasswordField(20);
        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(passwordField, gbc);

        JLabel jdbcLabel = new JLabel("JDBC Driver:");
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.fill = GridBagConstraints.NONE;
        mainPanel.add(jdbcLabel, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));

        JButton uploadButton = new JButton("Upload From Disk");
        uploadButton.addActionListener(e -> {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
            int result = fileChooser.showOpenDialog(this);
            if (result == JFileChooser.APPROVE_OPTION) {
                jdbcDriverPath = fileChooser.getSelectedFile().getAbsolutePath();
                JOptionPane.showMessageDialog(this,
                    "Selected file: " + jdbcDriverPath);
            }
        });
        buttonPanel.add(uploadButton);

        JButton downloadButton = new JButton("DownLoad From Web");
        downloadButton.addActionListener(e -> downloadJdbcDriver());
        buttonPanel.add(downloadButton);

        gbc.gridx = 1;
        gbc.gridy = 5;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.WEST;
        mainPanel.add(buttonPanel, gbc);

        JPanel actionButtonPanel = new JPanel();
        actionButtonPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 0));

        JButton saveButton = new JButton("Save");
        saveButton.setPreferredSize(new Dimension(100, 40));
        saveButton.addActionListener(e -> saveDetails());
        actionButtonPanel.add(saveButton);

        JButton exitButton = new JButton("Exit");
        exitButton.setPreferredSize(new Dimension(100, 40));
        exitButton.addActionListener(e -> System.exit(0));
        actionButtonPanel.add(exitButton);

        gbc.gridx = 0;
        gbc.gridy = 6;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.insets = new Insets(20, 10, 10, 10);
        mainPanel.add(actionButtonPanel, gbc);

        add(mainPanel);
    }

    private void downloadJdbcDriver() {
        String database = (String) dbComboBox.getSelectedItem();
        String downloadUrl = "";
        String fileName = "";

        switch (database) {
            case "PostgreSQL":
                downloadUrl = "https://jdbc.postgresql.org/download/postgresql-42.7.3.jar";
                fileName = "postgresql-42.7.3.jar";
                break;
            case "MySQL":
                downloadUrl = "https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.3.0/mysql-connector-j-8.3.0.jar";
                fileName = "mysql-connector-j-8.3.0.jar";
                break;
            case "Oracle":
                JOptionPane.showMessageDialog(this,
                    "Oracle JDBC drivers require Oracle account login.\n" +
                    "Please download from: https://www.oracle.com/database/technologies/appdev/jdbc-downloads.html",
                    "Manual Download Required",
                    JOptionPane.INFORMATION_MESSAGE);
                return;
            case "MS-SQL":
                downloadUrl = "https://repo1.maven.org/maven2/com/microsoft/sqlserver/mssql-jdbc/12.6.1.jre11/mssql-jdbc-12.6.1.jre11.jar";
                fileName = "mssql-jdbc-12.6.1.jre11.jar";
                break;
            default:
                JOptionPane.showMessageDialog(this,
                    "Unknown database type",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
                return;
        }

        final String finalDownloadUrl = downloadUrl;
        final String finalFileName = fileName;

        new Thread(() -> {
            try {
                Path driversDir = Paths.get("jdbc-drivers");
                if (!Files.exists(driversDir)) {
                    Files.createDirectories(driversDir);
                }

                Path destination = driversDir.resolve(finalFileName);

                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this,
                        "Downloading " + finalFileName + "...\nThis may take a moment.",
                        "Download Started",
                        JOptionPane.INFORMATION_MESSAGE);
                });

                URL url = new URL(finalDownloadUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(30000);

                int responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    try (InputStream in = connection.getInputStream();
                         FileOutputStream out = new FileOutputStream(destination.toFile())) {

                        byte[] buffer = new byte[4096];
                        int bytesRead;
                        while ((bytesRead = in.read(buffer)) != -1) {
                            out.write(buffer, 0, bytesRead);
                        }
                    }

                    jdbcDriverPath = destination.toAbsolutePath().toString();

                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(this,
                            "Download complete!\nSaved to: " + jdbcDriverPath,
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);
                    });
                } else {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(this,
                            "Failed to download driver. HTTP response code: " + responseCode,
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    });
                }
            } catch (IOException ex) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(this,
                        "Error downloading driver: " + ex.getMessage(),
                        "Error",
                        JOptionPane.ERROR_MESSAGE);
                });
            }
        }).start();
    }

    private void saveDetails() {
        String database = (String) dbComboBox.getSelectedItem();
        String url = urlField.getText();
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        try (FileWriter writer = new FileWriter("dbdetails.txt")) {
            writer.write("Database: " + database + "\n");
            writer.write("Connection-URL: " + url + "\n");
            writer.write("Username: " + username + "\n");
            writer.write("Password: " + password + "\n");
            writer.write("JDBC Driver: " + jdbcDriverPath + "\n");

            JOptionPane.showMessageDialog(this, "Database details saved to dbdetails.txt!");

            this.dispose();

            SwingUtilities.invokeLater(() -> {
                TableDetailsForm tableForm = new TableDetailsForm();
                tableForm.setVisible(true);
            });

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                "Error saving file: " + ex.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            DatabaseSelectorApp app = new DatabaseSelectorApp();
            app.setVisible(true);
        });
    }
}
