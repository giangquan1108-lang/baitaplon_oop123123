package vn.edu.hust.hotel.ui;

import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Biểu mẫu hai cột: nhãn bên trái, ô nhập bên phải, các nút ở dòng cuối.
 */
public class FormPanel extends JPanel {

    private final GridBagConstraints c = new GridBagConstraints();
    private int row;

    public FormPanel(String title) {
        super(new GridBagLayout());
        if (title != null) {
            setBorder(BorderFactory.createTitledBorder(title));
        }
        c.insets = new Insets(3, 6, 3, 6);
        c.anchor = GridBagConstraints.WEST;
    }

    public FormPanel addRow(String label, JComponent field) {
        c.gridy = row++;
        c.gridx = 0;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        add(field, c);
        return this;
    }

    public FormPanel addButtons(JButton... buttons) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        for (JButton button : buttons) {
            panel.add(button);
        }
        c.gridy = row++;
        c.gridx = 0;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        add(panel, c);
        c.gridwidth = 1;
        return this;
    }

    /** Đẩy các dòng lên trên khi biểu mẫu được kéo cao hơn nội dung. */
    public FormPanel fillRest() {
        c.gridy = row++;
        c.gridx = 0;
        c.weighty = 1;
        add(new JLabel(), c);
        c.weighty = 0;
        return this;
    }
}
