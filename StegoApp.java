import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.nio.charset.StandardCharsets;

public class StegoApp extends JFrame {

    private final TextProcess processor = new TextProcess();
    private File encodeFile;
    private File decodeFile;

    private JLabel encodeFileLabel;
    private JLabel capacityLabel;
    private JPasswordField encodePassword;
    private JTextArea secretInput;

    private JLabel decodeFileLabel;
    private JPasswordField decodePassword;
    private JTextArea secretOutput;

    public StegoApp() {
        setTitle("Стеганография UTF-8");
        setSize(540, 440);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Встроить", makeEncodeTab());
        tabs.addTab("Извлечь", makeDecodeTab());
        add(tabs);
    }

    private JPanel makeEncodeTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton pickBtn = new JButton("Выбрать TXT...");
        encodeFileLabel = new JLabel("Файл не выбран");
        JPanel fileRow = new JPanel(new BorderLayout(8, 0));
        fileRow.add(pickBtn, BorderLayout.WEST);
        fileRow.add(encodeFileLabel, BorderLayout.CENTER);

        capacityLabel = new JLabel("Вместимость: —");
        encodePassword = new JPasswordField();
        JPanel passRow = new JPanel(new BorderLayout(8, 0));
        passRow.add(new JLabel("Пароль:"), BorderLayout.WEST);
        passRow.add(encodePassword, BorderLayout.CENTER);

        JPanel top = new JPanel(new GridLayout(3, 1, 6, 6));
        top.add(fileRow);
        top.add(capacityLabel);
        top.add(passRow);

        secretInput = new JTextArea();
        secretInput.setLineWrap(true);
        secretInput.setWrapStyleWord(true);
        JScrollPane textScroll = new JScrollPane(secretInput);
        textScroll.setBorder(BorderFactory.createTitledBorder("Секретное сообщение"));

        JButton saveBtn = new JButton("Встроить и сохранить");
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(saveBtn);

        panel.add(top, BorderLayout.NORTH);
        panel.add(textScroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);

        pickBtn.addActionListener(e -> {
            File f = pickTxtFile();
            if (f != null) {
                encodeFile = f;
                encodeFileLabel.setText(f.getName() + " (" + f.length() + " Б)");
                refreshCapacity();
            }
        });

        secretInput.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshCapacity(); }
            public void removeUpdate(DocumentEvent e) { refreshCapacity(); }
            public void changedUpdate(DocumentEvent e) { refreshCapacity(); }
        });

        saveBtn.addActionListener(e -> doEncode());
        return panel;
    }

    private JPanel makeDecodeTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JButton pickBtn = new JButton("Выбрать TXT...");
        decodeFileLabel = new JLabel("Файл не выбран");
        JButton decodeBtn = new JButton("Извлечь");
        JPanel fileRow = new JPanel(new BorderLayout(8, 0));
        fileRow.add(pickBtn, BorderLayout.WEST);
        fileRow.add(decodeFileLabel, BorderLayout.CENTER);
        fileRow.add(decodeBtn, BorderLayout.EAST);

        decodePassword = new JPasswordField();
        JPanel passRow = new JPanel(new BorderLayout(8, 0));
        passRow.add(new JLabel("Пароль:"), BorderLayout.WEST);
        passRow.add(decodePassword, BorderLayout.CENTER);

        JPanel top = new JPanel(new GridLayout(2, 1, 6, 6));
        top.add(fileRow);
        top.add(passRow);

        secretOutput = new JTextArea();
        secretOutput.setEditable(false);
        secretOutput.setLineWrap(true);
        secretOutput.setWrapStyleWord(true);
        JScrollPane outScroll = new JScrollPane(secretOutput);
        outScroll.setBorder(BorderFactory.createTitledBorder("Извлечённое сообщение"));

        panel.add(top, BorderLayout.NORTH);
        panel.add(outScroll, BorderLayout.CENTER);

        pickBtn.addActionListener(e -> {
            File f = pickTxtFile();
            if (f != null) {
                decodeFile = f;
                decodeFileLabel.setText(f.getName() + " (" + f.length() + " Б)");
            }
        });

        decodeBtn.addActionListener(e -> doDecode());
        return panel;
    }

    private File pickTxtFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Текстовые файлы (*.txt)", "txt"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            return chooser.getSelectedFile();
        }
        return null;
    }

    private void refreshCapacity() {
        if (encodeFile == null) {
            capacityLabel.setText("Вместимость: —");
            return;
        }
        try {
            String text = processor.readText(encodeFile);
            int cap = processor.getCapacityBytes(text);
            int used = secretInput.getText().getBytes(StandardCharsets.UTF_8).length;
            capacityLabel.setText("Вместимость: " + used + " / " + cap + " байт");
        } catch (Exception ex) {
            capacityLabel.setText("Ошибка: " + ex.getMessage());
        }
    }

    private void doEncode() {
        if (encodeFile == null) {
            showError("Выберите исходный файл.");
            return;
        }
        String msg = secretInput.getText();
        if (msg.isEmpty()) {
            showError("Введите сообщение.");
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("encoded_text.txt"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File out = chooser.getSelectedFile();
            if (!out.getName().toLowerCase().endsWith(".txt")) {
                out = new File(out.getAbsolutePath() + ".txt");
            }
            try {
                String container = processor.readText(encodeFile);
                String pass = new String(encodePassword.getPassword());
                String stego = processor.encode(container, msg.getBytes(StandardCharsets.UTF_8), pass);
                processor.writeText(stego, out);
                JOptionPane.showMessageDialog(
                    this,
                    "Готово! Размер до: " + encodeFile.length() + " Б, после: " + out.length() + " Б"
                );
            } catch (Exception ex) {
                showError(ex.getMessage());
            }
        }
    }

    private void doDecode() {
        if (decodeFile == null) {
            showError("Выберите файл для извлечения.");
            return;
        }
        try {
            String stego = processor.readText(decodeFile);
            String pass = new String(decodePassword.getPassword());
            byte[] data = processor.decode(stego, pass);
            secretOutput.setText(new String(data, StandardCharsets.UTF_8));
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StegoApp().setVisible(true));
    }
}