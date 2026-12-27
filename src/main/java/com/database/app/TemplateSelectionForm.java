package com.database.app;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.json.JSONArray;
import org.json.JSONObject;

public class TemplateSelectionForm extends JFrame {

    private static final String HTEMPLATE_PATH = "HTemplate/";
    private static final String SRC_MAIN_JAVA_PATH = HTEMPLATE_PATH + "src/main/java/com/htemplate/";
    private static final String MODEL_PATH = SRC_MAIN_JAVA_PATH + "model/";
    private static final String RESOURCES_PATH = HTEMPLATE_PATH + "src/main/resources/";
    private static final String META_INF_PATH = RESOURCES_PATH + "META-INF/";
    private static final String DB_DETAILS_PATH = "dbdetails.txt";
    private static final String POM_XML_PATH = HTEMPLATE_PATH + "pom.xml";
    private static final String GITHUB_API_URL = "https://api.github.com/repos/hibernate/hibernate-orm/branches";
    private static final String MAVEN_CENTRAL_API_URL = "https://search.maven.org/solrsearch/select?q=g:org.hibernate+AND+a:hibernate-core&rows=100&wt=json";

    private String dbUrl;
    private String dbUsername;
    private String dbPassword;
    private JComboBox<String> hibernateVersionComboBox;

    public TemplateSelectionForm() {
        setTitle("Template Selection");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(450, 350);
        setLocationRelativeTo(null);

        loadDatabaseDetails();
        initComponents();
    }

    private void initComponents() {
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new GridBagLayout());
        mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        JLabel titleLabel = new JLabel("Choose Template");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        mainPanel.add(titleLabel, gbc);

        JLabel versionLabel = new JLabel("Hibernate Version:");
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.WEST;
        mainPanel.add(versionLabel, gbc);

        hibernateVersionComboBox = new JComboBox<>();
        hibernateVersionComboBox.addItem("Loading...");
        gbc.gridx = 1;
        gbc.gridy = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        mainPanel.add(hibernateVersionComboBox, gbc);

        loadHibernateBranches();

        JButton jpaButton = new JButton("JPA");
        jpaButton.setPreferredSize(new Dimension(100, 40));
        jpaButton.addActionListener(e -> {
            try {
                String selectedVersion = (String) hibernateVersionComboBox.getSelectedItem();
                if (selectedVersion == null || selectedVersion.equals("Loading...") ||
                    selectedVersion.equals("Unable to load versions") || selectedVersion.equals("Error loading versions")) {
                    JOptionPane.showMessageDialog(this,
                        "Please select a valid Hibernate version first.",
                        "Invalid Selection",
                        JOptionPane.WARNING_MESSAGE);
                    return;
                }

                recreateHTemplateFolder();
                updatePomWithHibernateDependency(selectedVersion);
                createPersistenceXml();
                addJPAAnnotationsToPOJOs();
                JOptionPane.showMessageDialog(this, "JPA template selected! persistence.xml and pom.xml updated successfully.\nJPA annotations added to all POJOs.");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                    "Error creating persistence.xml: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        });
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.CENTER;
        mainPanel.add(jpaButton, gbc);

        JButton legacyButton = new JButton("Legacy");
        legacyButton.setPreferredSize(new Dimension(100, 40));
        legacyButton.addActionListener(e -> {
            try {
                String selectedVersion = (String) hibernateVersionComboBox.getSelectedItem();
                if (selectedVersion == null || selectedVersion.equals("Loading...") ||
                    selectedVersion.equals("Unable to load versions") || selectedVersion.equals("Error loading versions")) {
                    JOptionPane.showMessageDialog(this,
                        "Please select a valid Hibernate version first.",
                        "Invalid Selection",
                        JOptionPane.WARNING_MESSAGE);
                    return;
                }

                recreateHTemplateFolder();
                updatePomWithHibernateDependency(selectedVersion);
                createHibernateCfgXml();
                JOptionPane.showMessageDialog(this, "Legacy template selected! hibernate.cfg.xml and pom.xml updated successfully.");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                    "Error creating hibernate.cfg.xml: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        });
        gbc.gridx = 1;
        gbc.gridy = 2;
        mainPanel.add(legacyButton, gbc);

        JButton downloadReproducerButton = new JButton("Download Reproducer");
        downloadReproducerButton.setPreferredSize(new Dimension(200, 40));
        downloadReproducerButton.addActionListener(e -> downloadReproducer());
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        mainPanel.add(downloadReproducerButton, gbc);

        JButton backButton = new JButton("Back");
        backButton.setPreferredSize(new Dimension(100, 40));
        backButton.addActionListener(e -> {
            this.dispose();
            SwingUtilities.invokeLater(() -> {
                TableDetailsForm tableForm = new TableDetailsForm();
                tableForm.setVisible(true);
            });
        });
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.CENTER;
        mainPanel.add(backButton, gbc);

        JButton exitButton = new JButton("Exit");
        exitButton.setPreferredSize(new Dimension(100, 40));
        exitButton.addActionListener(e -> {
            // Delete dbdetails.txt file before exiting
            try {
                File dbDetailsFile = new File(DB_DETAILS_PATH);
                if (dbDetailsFile.exists()) {
                    if (dbDetailsFile.delete()) {
                        System.out.println("Database details file deleted successfully.");
                    } else {
                        System.err.println("Failed to delete database details file.");
                    }
                }
            } catch (Exception ex) {
                System.err.println("Error deleting database details file: " + ex.getMessage());
            }
            System.exit(0);
        });
        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.gridwidth = 1;
        gbc.anchor = GridBagConstraints.CENTER;
        mainPanel.add(exitButton, gbc);

        add(mainPanel);
    }

    private void loadHibernateBranches() {
        new Thread(() -> {
            try {
                List<String> branches = fetchBranchesFromGitHub();

                SwingUtilities.invokeLater(() -> {
                    hibernateVersionComboBox.removeAllItems();
                    if (branches.isEmpty()) {
                        hibernateVersionComboBox.addItem("Unable to load versions");
                    } else {
                        for (String branch : branches) {
                            hibernateVersionComboBox.addItem(branch);
                        }
                    }
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    hibernateVersionComboBox.removeAllItems();
                    hibernateVersionComboBox.addItem("Error loading versions");
                    System.err.println("Error fetching branches: " + ex.getMessage());
                });
            }
        }).start();
    }

    private List<String> fetchBranchesFromGitHub() throws IOException {
        List<String> branches = new ArrayList<>();

        URL url = new URL(GITHUB_API_URL);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("Accept", "application/vnd.github.v3+json");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);

        int responseCode = connection.getResponseCode();
        if (responseCode == HttpURLConnection.HTTP_OK) {
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream())
            );
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            JSONArray jsonArray = new JSONArray(response.toString());
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject branch = jsonArray.getJSONObject(i);
                String branchName = branch.getString("name");
                branches.add(branchName);
            }
        } else {
            throw new IOException("HTTP request failed with code: " + responseCode);
        }

        return branches;
    }

    private void downloadReproducer() {
        File htemplateDir = new File(HTEMPLATE_PATH);

        if (!htemplateDir.exists() || !htemplateDir.isDirectory()) {
            JOptionPane.showMessageDialog(this,
                "HTemplate directory not found. Please create tables first.",
                "Directory Not Found",
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save HTemplate as ZIP");
        fileChooser.setSelectedFile(new File("HTemplate.zip"));
        fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);

        int userSelection = fileChooser.showSaveDialog(this);

        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File zipFile = fileChooser.getSelectedFile();

            if (!zipFile.getName().endsWith(".zip")) {
                zipFile = new File(zipFile.getAbsolutePath() + ".zip");
            }

            final File finalZipFile = zipFile;

            new Thread(() -> {
                try {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(this,
                            "Creating ZIP file...\nThis may take a moment.",
                            "Creating ZIP",
                            JOptionPane.INFORMATION_MESSAGE);
                    });

                    zipDirectory(htemplateDir.toPath(), finalZipFile.toPath());

                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(this,
                            "HTemplate successfully saved to:\n" + finalZipFile.getAbsolutePath(),
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);
                    });

                    // Delete the HTemplate directory after successful download
                    try {
                        System.out.println("Deleting HTemplate directory after successful download...");
                        deleteDirectory(htemplateDir);
                        System.out.println("HTemplate directory deleted successfully.");
                    } catch (IOException deleteEx) {
                        System.err.println("Error deleting HTemplate directory: " + deleteEx.getMessage());
                        SwingUtilities.invokeLater(() -> {
                            JOptionPane.showMessageDialog(this,
                                "Warning: Could not delete HTemplate directory:\n" + deleteEx.getMessage(),
                                "Warning",
                                JOptionPane.WARNING_MESSAGE);
                        });
                    }

                } catch (IOException ex) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(this,
                            "Error creating ZIP file: " + ex.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE);
                    });
                    ex.printStackTrace();
                }
            }).start();
        }
    }

    private void zipDirectory(Path sourceDir, Path zipFilePath) throws IOException {
        // Convert to absolute path to ensure getParent() doesn't return null
        Path absoluteSourceDir = sourceDir.toAbsolutePath();
        Path basePath = absoluteSourceDir.getParent();

        try (ZipOutputStream zipOut = new ZipOutputStream(new FileOutputStream(zipFilePath.toFile()))) {
            Files.walk(absoluteSourceDir)
                .filter(path -> !Files.isDirectory(path))
                .forEach(path -> {
                    try {
                        Path relativePath = basePath.relativize(path);
                        ZipEntry zipEntry = new ZipEntry(relativePath.toString().replace("\\", "/"));
                        zipOut.putNextEntry(zipEntry);
                        Files.copy(path, zipOut);
                        zipOut.closeEntry();
                    } catch (IOException e) {
                        throw new RuntimeException("Error zipping file: " + path, e);
                    }
                });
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

            dbUrl = dbConfig.getOrDefault("Connection-URL", "jdbc:postgresql://localhost:5432/demo");
            dbUsername = dbConfig.getOrDefault("Username", "postgres");
            dbPassword = dbConfig.getOrDefault("Password", "postgres");

        } catch (IOException e) {
            System.out.println("Error reading database configuration: " + e.getMessage());
            dbUrl = "jdbc:postgresql://localhost:5432/demo";
            dbUsername = "postgres";
            dbPassword = "postgres";
        }
    }

    private void createPersistenceXml() throws IOException {
        File directory = new File(META_INF_PATH);
        if (!directory.exists()) {
            directory.mkdirs();
        }

        String fileName = META_INF_PATH + "persistence.xml";
        try (FileWriter writer = new FileWriter(fileName)) {
            writer.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            writer.write("<persistence xmlns=\"http://xmlns.jcp.org/xml/ns/persistence\"\n");
            writer.write("             xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\n");
            writer.write("             xsi:schemaLocation=\"http://xmlns.jcp.org/xml/ns/persistence\n");
            writer.write("             http://xmlns.jcp.org/xml/ns/persistence/persistence_2_1.xsd\"\n");
            writer.write("             version=\"2.1\">\n\n");
            writer.write("    <persistence-unit name=\"myPersistenceUnit\" transaction-type=\"RESOURCE_LOCAL\">\n");
            writer.write("        <provider>org.hibernate.jpa.HibernatePersistenceProvider</provider>\n\n");
            writer.write("        <properties>\n");
            writer.write("            <!-- Database connection settings -->\n");
            writer.write("            <property name=\"javax.persistence.jdbc.driver\" value=\"org.postgresql.Driver\"/>\n");
            writer.write("            <property name=\"javax.persistence.jdbc.url\" value=\"" + dbUrl + "\"/>\n");
            writer.write("            <property name=\"javax.persistence.jdbc.user\" value=\"" + dbUsername + "\"/>\n");
            writer.write("            <property name=\"javax.persistence.jdbc.password\" value=\"" + dbPassword + "\"/>\n\n");
            writer.write("            <!-- Hibernate settings -->\n");
            writer.write("            <property name=\"hibernate.dialect\" value=\"org.hibernate.dialect.PostgreSQLDialect\"/>\n");
            writer.write("            <property name=\"hibernate.hbm2ddl.auto\" value=\"update\"/>\n");
            writer.write("            <property name=\"hibernate.show_sql\" value=\"true\"/>\n");
            writer.write("            <property name=\"hibernate.format_sql\" value=\"true\"/>\n");
            writer.write("        </properties>\n");
            writer.write("    </persistence-unit>\n\n");
            writer.write("</persistence>\n");
        }

        System.out.println("persistence.xml created at: " + fileName);
    }

    private void createHibernateCfgXml() throws IOException {
        File directory = new File(RESOURCES_PATH);
        if (!directory.exists()) {
            directory.mkdirs();
        }

        String fileName = RESOURCES_PATH + "hibernate.cfg.xml";
        try (FileWriter writer = new FileWriter(fileName)) {
            writer.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            writer.write("<!DOCTYPE hibernate-configuration PUBLIC\n");
            writer.write("        \"-//Hibernate/Hibernate Configuration DTD 3.0//EN\"\n");
            writer.write("        \"http://hibernate.sourceforge.net/hibernate-configuration-3.0.dtd\">\n\n");
            writer.write("<hibernate-configuration>\n");
            writer.write("    <session-factory>\n");
            writer.write("        <!-- Database connection settings -->\n");
            writer.write("        <property name=\"hibernate.connection.driver_class\">org.postgresql.Driver</property>\n");
            writer.write("        <property name=\"hibernate.connection.url\">" + dbUrl + "</property>\n");
            writer.write("        <property name=\"hibernate.connection.username\">" + dbUsername + "</property>\n");
            writer.write("        <property name=\"hibernate.connection.password\">" + dbPassword + "</property>\n\n");
            writer.write("        <!-- JDBC connection pool settings -->\n");
            writer.write("        <property name=\"hibernate.connection.pool_size\">10</property>\n\n");
            writer.write("        <!-- SQL dialect -->\n");
            writer.write("        <property name=\"hibernate.dialect\">org.hibernate.dialect.PostgreSQLDialect</property>\n\n");
            writer.write("        <!-- Echo all executed SQL to stdout -->\n");
            writer.write("        <property name=\"hibernate.show_sql\">true</property>\n");
            writer.write("        <property name=\"hibernate.format_sql\">true</property>\n\n");
            writer.write("        <!-- Drop and re-create the database schema on startup -->\n");
            writer.write("        <property name=\"hibernate.hbm2ddl.auto\">update</property>\n\n");
            writer.write("        <!-- Mapping files or annotated classes -->\n");
            writer.write("        <!-- <mapping class=\"com.htemplate.model.YourEntity\"/> -->\n\n");
            writer.write("    </session-factory>\n");
            writer.write("</hibernate-configuration>\n");
        }

        System.out.println("hibernate.cfg.xml created at: " + fileName);
    }

    private void updatePomWithHibernateDependency(String branchName) throws IOException {
        String hibernateVersion = getHibernateVersionFromBranch(branchName);

        File pomFile = new File(POM_XML_PATH);
        if (!pomFile.exists()) {
            throw new IOException("pom.xml not found at: " + POM_XML_PATH);
        }

        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(pomFile))) {
            String line;
            boolean inDependencies = false;
            boolean hasHibernateDependency = false;
            boolean isEmptyDependencies = false;

            while ((line = reader.readLine()) != null) {
                if (line.contains("<dependencies>")) {
                    inDependencies = true;
                    content.append(line).append("\n");

                    // Check if next line is a comment (empty dependencies)
                    String nextLine = reader.readLine();
                    if (nextLine != null && nextLine.contains("<!-- Dependencies will be added here -->")) {
                        isEmptyDependencies = true;
                        // Add dependencies right after opening tag
                        content.append("        <dependency>\n");
                        content.append("            <groupId>org.hibernate</groupId>\n");
                        content.append("            <artifactId>hibernate-core</artifactId>\n");
                        content.append("            <version>").append(hibernateVersion).append("</version>\n");
                        content.append("        </dependency>\n");
                        content.append("        <dependency>\n");
                        content.append("            <groupId>org.postgresql</groupId>\n");
                        content.append("            <artifactId>postgresql</artifactId>\n");
                        content.append("            <version>42.7.2</version>\n");
                        content.append("        </dependency>\n");
                        content.append("        <dependency>\n");
                        content.append("            <groupId>jakarta.persistence</groupId>\n");
                        content.append("            <artifactId>jakarta.persistence-api</artifactId>\n");
                        content.append("            <version>3.1.0</version>\n");
                        content.append("        </dependency>\n");
                        hasHibernateDependency = true;
                        continue; // Skip the comment line
                    } else if (nextLine != null) {
                        content.append(nextLine).append("\n");
                    }
                }

                if (inDependencies && line.contains("<groupId>org.hibernate</groupId>") && !isEmptyDependencies) {
                    hasHibernateDependency = true;
                    content.append(line).append("\n");

                    while ((line = reader.readLine()) != null) {
                        if (line.contains("<version>")) {
                            content.append("            <version>").append(hibernateVersion).append("</version>\n");
                        } else {
                            content.append(line).append("\n");
                            if (line.contains("</dependency>")) {
                                break;
                            }
                        }
                    }
                } else {
                    content.append(line).append("\n");
                }
            }

            if (!hasHibernateDependency && !isEmptyDependencies) {
                int buildIndex = content.indexOf("<build>");
                if (buildIndex == -1) {
                    buildIndex = content.indexOf("</project>");
                }

                if (buildIndex != -1) {
                    String dependenciesSection = "\n    <dependencies>\n" +
                        "        <dependency>\n" +
                        "            <groupId>org.hibernate</groupId>\n" +
                        "            <artifactId>hibernate-core</artifactId>\n" +
                        "            <version>" + hibernateVersion + "</version>\n" +
                        "        </dependency>\n" +
                        "        <dependency>\n" +
                        "            <groupId>org.postgresql</groupId>\n" +
                        "            <artifactId>postgresql</artifactId>\n" +
                        "            <version>42.7.2</version>\n" +
                        "        </dependency>\n" +
                        "        <dependency>\n" +
                        "            <groupId>jakarta.persistence</groupId>\n" +
                        "            <artifactId>jakarta.persistence-api</artifactId>\n" +
                        "            <version>3.1.0</version>\n" +
                        "        </dependency>\n" +
                        "    </dependencies>\n\n";
                    content.insert(buildIndex, dependenciesSection);
                }
            }
        }

        try (FileWriter writer = new FileWriter(pomFile)) {
            writer.write(content.toString());
        }

        System.out.println("pom.xml updated with Hibernate version: " + hibernateVersion);
    }

    private String getHibernateVersionFromBranch(String branchName) throws IOException {
        String versionPrefix = extractVersionPrefix(branchName);

        try {
            URL url = new URL(MAVEN_CENTRAL_API_URL);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream())
                );
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject jsonResponse = new JSONObject(response.toString());
                JSONObject responseObj = jsonResponse.getJSONObject("response");
                JSONArray docs = responseObj.getJSONArray("docs");

                String latestVersion = versionPrefix + ".0.Final";
                for (int i = 0; i < docs.length(); i++) {
                    JSONObject doc = docs.getJSONObject(i);

                    // Check if "v" field exists before accessing it
                    if (doc.has("v")) {
                        String version = doc.getString("v");

                        if (version.startsWith(versionPrefix + ".")) {
                            latestVersion = version;
                            break;
                        }
                    }
                }

                return latestVersion;
            } else {
                System.out.println("Warning: Could not fetch version from Maven Central, using default: " + versionPrefix + ".0.Final");
                return versionPrefix + ".0.Final";
            }
        } catch (Exception e) {
            System.out.println("Warning: Error fetching version from Maven Central: " + e.getMessage());
            return versionPrefix + ".0.Final";
        }
    }

    private String extractVersionPrefix(String branchName) {
        if (branchName.matches("\\d+\\.\\d+")) {
            return branchName;
        }

        String[] parts = branchName.split("[^0-9.]");
        for (String part : parts) {
            if (part.matches("\\d+\\.\\d+")) {
                return part;
            }
        }

        return "6.6";
    }

    private void recreateHTemplateFolder() throws IOException {
        File htemplateDir = new File(HTEMPLATE_PATH);
        File oldModelDir = new File(MODEL_PATH);

        // Save existing POJOs content if they exist
        Map<String, String> existingPojos = new HashMap<>();
        if (oldModelDir.exists() && oldModelDir.isDirectory()) {
            File[] pojoFiles = oldModelDir.listFiles((dir, name) -> name.endsWith(".java"));
            if (pojoFiles != null) {
                for (File pojoFile : pojoFiles) {
                    // Read the entire file content into memory before deletion
                    StringBuilder content = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(new FileReader(pojoFile))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            content.append(line).append("\n");
                        }
                    }
                    existingPojos.put(pojoFile.getName(), content.toString());
                }
            }
        }

        // Delete existing HTemplate folder
        if (htemplateDir.exists()) {
            System.out.println("Deleting existing HTemplate folder...");
            deleteDirectory(htemplateDir);
            System.out.println("Existing HTemplate folder deleted.");
        }

        // Create new Maven project structure
        System.out.println("Creating new HTemplate Maven project structure...");
        createMavenStructure();

        // Restore POJOs to new structure
        if (!existingPojos.isEmpty()) {
            System.out.println("Restoring " + existingPojos.size() + " existing POJO(s)...");
            File newModelDir = new File(MODEL_PATH);
            for (Map.Entry<String, String> entry : existingPojos.entrySet()) {
                try (FileWriter writer = new FileWriter(new File(newModelDir, entry.getKey()))) {
                    writer.write(entry.getValue());
                }
            }
            System.out.println("POJOs restored successfully.");
        }

        // Create base pom.xml
        createBasePomXml();

        System.out.println("New HTemplate Maven project created successfully.");
    }

    private void createMavenStructure() throws IOException {
        // Create Maven directory structure
        File[] directories = {
            new File(MODEL_PATH),
            new File(RESOURCES_PATH),
            new File(META_INF_PATH),
            new File(HTEMPLATE_PATH + "src/test/java"),
            new File(HTEMPLATE_PATH + "src/test/resources")
        };

        for (File dir : directories) {
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IOException("Failed to create directory: " + dir.getAbsolutePath());
            }
        }
    }

    private void createBasePomXml() throws IOException {
        File pomFile = new File(POM_XML_PATH);

        try (FileWriter writer = new FileWriter(pomFile)) {
            writer.write("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
            writer.write("<project xmlns=\"http://maven.apache.org/POM/4.0.0\"\n");
            writer.write("         xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"\n");
            writer.write("         xsi:schemaLocation=\"http://maven.apache.org/POM/4.0.0\n");
            writer.write("         http://maven.apache.org/xsd/maven-4.0.0.xsd\">\n");
            writer.write("    <modelVersion>4.0.0</modelVersion>\n\n");
            writer.write("    <groupId>com.htemplate</groupId>\n");
            writer.write("    <artifactId>htemplate</artifactId>\n");
            writer.write("    <version>1.0-SNAPSHOT</version>\n");
            writer.write("    <packaging>jar</packaging>\n\n");
            writer.write("    <name>HTemplate</name>\n");
            writer.write("    <description>Hibernate Template Project</description>\n\n");
            writer.write("    <properties>\n");
            writer.write("        <maven.compiler.source>11</maven.compiler.source>\n");
            writer.write("        <maven.compiler.target>11</maven.compiler.target>\n");
            writer.write("        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>\n");
            writer.write("    </properties>\n\n");
            writer.write("    <dependencies>\n");
            writer.write("        <!-- Dependencies will be added here -->\n");
            writer.write("    </dependencies>\n\n");
            writer.write("    <build>\n");
            writer.write("        <plugins>\n");
            writer.write("            <plugin>\n");
            writer.write("                <groupId>org.apache.maven.plugins</groupId>\n");
            writer.write("                <artifactId>maven-compiler-plugin</artifactId>\n");
            writer.write("                <version>3.11.0</version>\n");
            writer.write("                <configuration>\n");
            writer.write("                    <source>11</source>\n");
            writer.write("                    <target>11</target>\n");
            writer.write("                </configuration>\n");
            writer.write("            </plugin>\n");
            writer.write("        </plugins>\n");
            writer.write("    </build>\n\n");
            writer.write("</project>\n");
        }

        System.out.println("Base pom.xml created at: " + POM_XML_PATH);
    }

    private void deleteDirectory(File directory) throws IOException {
        if (directory.isDirectory()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    deleteDirectory(file);
                }
            }
        }

        if (!directory.delete()) {
            throw new IOException("Failed to delete: " + directory.getAbsolutePath());
        }
    }

    private void addJPAAnnotationsToPOJOs() throws IOException {
        File modelDir = new File(MODEL_PATH);
        if (!modelDir.exists() || !modelDir.isDirectory()) {
            System.out.println("Model directory not found. No POJOs to update.");
            return;
        }

        File[] pojoFiles = modelDir.listFiles((dir, name) -> name.endsWith(".java"));
        if (pojoFiles == null || pojoFiles.length == 0) {
            System.out.println("No POJO files found to update.");
            return;
        }

        for (File pojoFile : pojoFiles) {
            addJPAAnnotationsToFile(pojoFile);
        }

        System.out.println("JPA annotations added to " + pojoFiles.length + " POJO(s).");
    }

    private void addJPAAnnotationsToFile(File pojoFile) throws IOException {
        // Read the entire file
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(pojoFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }

        String originalContent = content.toString();

        // Skip if already has @Entity annotation
        if (originalContent.contains("@Entity")) {
            System.out.println("File " + pojoFile.getName() + " already has JPA annotations. Skipping.");
            return;
        }

        // Extract class name from file name
        String className = pojoFile.getName().replace(".java", "");

        StringBuilder newContent = new StringBuilder();
        boolean packageFound = false;
        boolean importsAdded = false;
        boolean classAnnotated = false;
        boolean inClass = false;

        try (BufferedReader reader = new BufferedReader(new FileReader(pojoFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // Add package declaration
                if (line.startsWith("package ")) {
                    newContent.append(line).append("\n");
                    packageFound = true;
                    continue;
                }

                // Add imports after package declaration
                if (packageFound && !importsAdded && !line.trim().isEmpty()) {
                    newContent.append("\n");
                    newContent.append("import jakarta.persistence.Entity;\n");
                    newContent.append("import jakarta.persistence.Table;\n");
                    newContent.append("import jakarta.persistence.Column;\n");
                    newContent.append("import jakarta.persistence.Id;\n");
                    newContent.append("\n");
                    importsAdded = true;
                }

                // Add class-level annotations
                if (line.contains("public class " + className)) {
                    if (!classAnnotated) {
                        newContent.append("@Entity\n");
                        newContent.append("@Table(name = \"").append(className.toLowerCase()).append("\")\n");
                        classAnnotated = true;
                    }
                    newContent.append(line).append("\n");
                    inClass = true;
                    continue;
                }

                // Add field annotations
                if (inClass && line.trim().startsWith("private ")) {
                    // Check if next field is likely a primary key (id, ID, or ends with Id)
                    String fieldLine = line.trim();
                    String fieldName = extractFieldName(fieldLine);

                    if (fieldName != null && (fieldName.equalsIgnoreCase("id") || fieldName.endsWith("Id"))) {
                        newContent.append("    @Id\n");
                        newContent.append("    @Column(name = \"").append(fieldName).append("\")\n");
                    } else {
                        newContent.append("    @Column(name = \"").append(fieldName != null ? fieldName : "unknown").append("\")\n");
                    }
                }

                newContent.append(line).append("\n");
            }
        }

        // Write the updated content back to the file
        try (FileWriter writer = new FileWriter(pojoFile)) {
            writer.write(newContent.toString());
        }

        System.out.println("Added JPA annotations to: " + pojoFile.getName());
    }

    private String extractFieldName(String fieldLine) {
        // Extract field name from a line like "private String name;"
        String[] parts = fieldLine.split("\\s+");
        if (parts.length >= 3) {
            String nameWithSemicolon = parts[2];
            return nameWithSemicolon.replace(";", "");
        }
        return null;
    }
}
