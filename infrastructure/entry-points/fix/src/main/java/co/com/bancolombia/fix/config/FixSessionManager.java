package co.com.bancolombia.fix.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import quickfix.Application;
import quickfix.ConfigError;
import quickfix.Initiator;
import quickfix.JdbcLogFactory;
import quickfix.JdbcStoreFactory;
import quickfix.SessionSettings;
import quickfix.SocketInitiator;

import javax.sql.DataSource;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.file.FileSystems;
import java.util.concurrent.atomic.AtomicBoolean;


@Component
@Slf4j
public class FixSessionManager {


    private final quickfix.MessageFactory messageFactory;
    private final AtomicBoolean started = new AtomicBoolean(false);
    private final String podName;
    private final DataSource dataSource;
    private Initiator initiator;

    public FixSessionManager(quickfix.MessageFactory messageFactory, @Value("${pod.pod-name}") String podName,
                             @Qualifier("murexDataSource") DataSource dataSource) {
        this.messageFactory = messageFactory;
        this.podName = podName;
        this.dataSource = dataSource;
    }

    static String extracrNumericFix(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        int dash = s.lastIndexOf('-');
        if (dash < 0 || dash == s.length() - 1) {
            return null;
        }
        String tail = s.substring(dash + 1);
        return tail.chars().allMatch(Character::isDigit) ? tail : null;
    }

    public void start(Application application) {
        if (!started.compareAndSet(false, true)) {
            log.info("FIX Initiator already started, skipping.");
            return;
        }

        try (InputStream cfgIn = openCfg()) {

            // 1) settings
            var settings = new SessionSettings(cfgIn);

            // 2) store / log factories
            JdbcStoreFactory storeFactory = new JdbcStoreFactory(settings);
            storeFactory.setDataSource(dataSource);
            JdbcLogFactory logFactory = new JdbcLogFactory(settings);
            logFactory.setDataSource(dataSource);


            // 3) initiator
            initiator = new SocketInitiator(application, storeFactory, settings, logFactory, messageFactory);

            initiator.start();
            log.info("FIX Initiator started with cfg at .config/fix-client.cfg");

        } catch (ConfigError e) {
            started.set(false);
            log.error("FIX configuration error: {}", e.getMessage(), e);
        } catch (Exception e) {
            started.set(false);
            log.error("Failed to start FIX Initiator", e);
        }
    }

    public void stop() {
        if (initiator != null) {
            try {
                initiator.stop();
                log.info("FIX Initiator stopped.");
            } finally {
                initiator = null;
                started.set(false);
            }
        }
    }

    // inyectar variable de entorno POD_NAME ms_0.... obterner el numero final despues del guion
    private InputStream openCfg() throws FileNotFoundException {
        File file;
        if (FileSystems.getDefault().getSeparator().contains("\\")) {
            file = new File("applications\\app-service\\src\\main\\resources\\", "clientOracle.cfg").getAbsoluteFile();

            return new FileInputStream(file);
        } else {
            String idx = extracrNumericFix(podName);
            String fname = "clientFile_" + idx + ".cfg";

            file = new File("/home/appuser/config", FilenameUtils.getName(fname));
            String fullPath = FilenameUtils.concat("/home/appuser/config", fname);
            log.info("EL NOMBRE DEL POD ES " + fname);
            return new FileInputStream(file);
        }

    }
}

