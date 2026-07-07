package com.haaenclean.test;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.android.server.atcommand.AtCommander;
import com.android.server.atcommand.AtResponse;
import com.android.server.atcommand.api.UnsolicitedResponse;
import com.android.server.atcommand.api.UnsolicitedResponseCallback;
import com.android.server.atcommand.api.SolicitedResponseCallback;
import com.android.server.atcommand.jssc.JsscSerial;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String TAG = "LrjTest";
    private static final int[] FLOW_CONTROL_VALUES = {
            0, 1, 2, 3, 4, 8, 12,
    };
    private static final String[] FLOW_CONTROL_LABELS = {
            "0 NONE",
            "1 RTSCTS_IN",
            "2 RTSCTS_OUT",
            "3 RTSCTS",
            "4 XONXOFF_IN",
            "8 XONXOFF_OUT",
            "12 XONXOFF",
    };
    private static final String[] DEV_PREFIXES = {"ttyUSB"};

    private Spinner spinnerPorts;
    private Spinner spinnerFlow;
    private EditText editBaud;
    private EditText editAt;
    private ScrollView scrollLog;
    private TextView textLog;
    private JsscSerial jsscSerial;
    private AtCommander atCommander;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    private final UnsolicitedResponseCallback unsolicitedCallback = new UnsolicitedResponseCallback() {
        @Override
        public void unsolicited(UnsolicitedResponse unsolicitedResponse) {
            String msg = "Unsolicited: " + unsolicitedResponse;
            Log.i(TAG, msg);
            runOnUiThread(() -> appendLog(msg));
        }
    };

    private final SolicitedResponseCallback solicitedCallback = new SolicitedResponseCallback() {
        @Override
        public void solicited(String str) {
            String msg = "Solicited: " + str;
            Log.i(TAG, msg);
            runOnUiThread(() -> appendLog(msg));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.xml.activity_main);

        spinnerPorts = findViewById(R.id.spinner_ports);
        spinnerFlow = findViewById(R.id.spinner_flow);
        editBaud = findViewById(R.id.edit_baud);
        editAt = findViewById(R.id.edit_at);
        scrollLog = findViewById(R.id.scroll_log);
        textLog = findViewById(R.id.text_log);
        editBaud.setText("115200");

        ArrayAdapter<String> flowAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item,
                Arrays.asList(FLOW_CONTROL_LABELS));
        spinnerFlow.setAdapter(flowAdapter);

        findViewById(R.id.btn_refresh).setOnClickListener(v -> refreshPortList());
        findViewById(R.id.btn_connect).setOnClickListener(v -> connectSerial());
        findViewById(R.id.btn_send_at).setOnClickListener(v -> sendAtCommand());

        refreshPortList();
    }

    @Override
    protected void onDestroy() {
        ioExecutor.shutdownNow();
        releaseSerial();
        super.onDestroy();
    }

    private void refreshPortList() {
        List<String> ports = discoverUsbSerialDevices();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, ports);
        spinnerPorts.setAdapter(adapter);
        appendLog("已扫描，共 " + ports.size() + " 个候选串口");
        if (ports.isEmpty()) {
            Toast.makeText(this, "未发现 ttyUSB 设备节点", Toast.LENGTH_LONG).show();
        }
    }

    /**
     * 枚举 /dev 下常见 USB 串口设备名（如 /dev/ttyUSB0）。
     */
    private List<String> discoverUsbSerialDevices() {
        List<String> out = new ArrayList<>();
        File dev = new File("/dev");
        File[] files = dev.listFiles();
        if (files == null) {
            appendLog("无法读取 /dev 目录");
            return out;
        }
        Arrays.sort(files, Comparator.comparing(File::getName));
        for (File f : files) {
            String name = f.getName();
            for (String prefix : DEV_PREFIXES) {
                if (name.startsWith(prefix) && name.length() > prefix.length()) {
                    out.add("/dev/" + name);
                    break;
                }
            }
        }
        return out;
    }

    private void connectSerial() {
        Object item = spinnerPorts.getSelectedItem();
        if (!(item instanceof String)) {
            Toast.makeText(this, "请先选择端口", Toast.LENGTH_SHORT).show();
            return;
        }
        String port = (String) item;
        int baud;
        try {
            baud = Integer.parseInt(editBaud.getText().toString().trim());
        } catch (NumberFormatException e) {
            Toast.makeText(this, "波特率无效", Toast.LENGTH_SHORT).show();
            return;
        }
        int flowPos = spinnerFlow.getSelectedItemPosition();
        if (flowPos < 0 || flowPos >= FLOW_CONTROL_VALUES.length) {
            flowPos = 0;
        }
        int flow = FLOW_CONTROL_VALUES[flowPos];

        releaseSerial();
        try {
            jsscSerial = new JsscSerial(port, baud, flow, unsolicitedCallback);
            jsscSerial.setSolicitedResponseCallback(solicitedCallback);
            atCommander = new AtCommander(jsscSerial);
            atCommander.init();
            appendLog("JsscSerial 已创建: port=" + port + " baud=" + baud + " flow=" + flow);
            appendLog("AtCommander 已绑定到当前 JsscSerial");
            Toast.makeText(this, "串口与 AtCommander 就绪", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Log.e(TAG, "JsscSerial 构造失败", t);
            appendLog("错误: " + t.getMessage());
            Toast.makeText(this, "打开失败: " + t.getMessage(), Toast.LENGTH_LONG).show();
            jsscSerial = null;
            atCommander = null;
        }
    }

    private void sendAtCommand() {
        if (jsscSerial == null || atCommander == null) {
            Toast.makeText(this, "请先点击「连接」成功后再发送", Toast.LENGTH_SHORT).show();
            return;
        }
        String command = editAt.getText().toString().trim();
        if (command.isEmpty()) {
            Toast.makeText(this, "请输入 AT 指令", Toast.LENGTH_SHORT).show();
            return;
        }
        appendLog(">>> 发送: " + command);
        final String cmdCopy = command;
        ioExecutor.execute(() -> {
            try {
                UserAtCommand userAt = new UserAtCommand(atCommander);
                AtResponse response = userAt.execute(cmdCopy);
                /*String out = formatAtResponse(response);
                runOnUiThread(() -> appendLog(out));*/
            } catch (Throwable t) {
                Log.e(TAG, "AT 执行失败", t);
                /*String err = "<<< 异常: " + t.getClass().getSimpleName() + ": " + t.getMessage();
                runOnUiThread(() -> appendLog(err));*/
            }
        });
    }

    private static String formatAtResponse(AtResponse response) {
        if (response == null) {
            return "<<< 响应为 null";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<<< 中间行:\n");
        List<String> info = response.getInformationalText();
        if (info == null || info.isEmpty()) {
            sb.append("(无)\n");
        } else {
            for (String line : info) {
                sb.append(line).append("\n");
            }
        }
        sb.append("<<< 最终行 status: ").append(response.getStatus()).append("\n");
        if (response.getAbstractFinalResponse() != null) {
            sb.append("<<< AbstractFinalResponse: ")
                    .append(response.getAbstractFinalResponse())
                    .append("\n");
        }
        return sb.toString();
    }

    private void releaseSerial() {
        if (jsscSerial != null) {
            try {
                jsscSerial.close();
            } catch (Throwable t) {
                Log.w(TAG, "关闭串口异常", t);
            }
            jsscSerial = null;
        }
        atCommander = null;
    }

    private void appendLog(String line) {
        textLog.append(line);
        textLog.append("\n");
        if (scrollLog != null) {
            scrollLog.post(() -> scrollLog.fullScroll(View.FOCUS_DOWN));
        }
    }
}
