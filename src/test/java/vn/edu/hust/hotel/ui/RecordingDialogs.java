package vn.edu.hust.hotel.ui;

import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

/**
 * Thay hộp thoại thật trong test: ghi lại thông báo, câu hỏi xác nhận trả lời theo {@link #answer}.
 */
public class RecordingDialogs implements UiUtils.Dialogs {

    public final List<String> errors = new ArrayList<>();
    public final List<String> infos = new ArrayList<>();
    public final List<String> confirms = new ArrayList<>();
    public boolean answer = true;

    public static RecordingDialogs install() {
        RecordingDialogs dialogs = new RecordingDialogs();
        UiUtils.setDialogs(dialogs);
        return dialogs;
    }

    public static void uninstall() {
        UiUtils.setDialogs(null);
    }

    @Override
    public void error(Component parent, String message) {
        errors.add(message);
    }

    @Override
    public void info(Component parent, String message) {
        infos.add(message);
    }

    @Override
    public boolean confirm(Component parent, String message) {
        confirms.add(message);
        return answer;
    }

    public String lastInfo() {
        return infos.isEmpty() ? null : infos.get(infos.size() - 1);
    }

    public String lastError() {
        return errors.isEmpty() ? null : errors.get(errors.size() - 1);
    }
}
