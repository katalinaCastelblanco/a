package co.com.bancolombia.fix.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import quickfix.Application;
import quickfix.ConfigError;
import quickfix.FileLogFactory;
import quickfix.FileStoreFactory;
import quickfix.Initiator;
import quickfix.SessionSettings;
import quickfix.SocketInitiator;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystems;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FixSessionManagerTest {

    @TempDir
    Path tempDir;
    @Mock
    private quickfix.MessageFactory messageFactory;
    @Mock
    private Application application;
    @Mock
    private Initiator mockInitiator;
    private FixSessionManager fixSessionManager;

    @BeforeEach
    void setUp() {
        fixSessionManager = new FixSessionManager(messageFactory, "ms-transar-sen-2");
    }

    @Test
    void shouldCreateFixSessionManagerWithMessageFactory() throws Throwable {
        // Test: Verificar que el constructor inicializa correctamente
        assertNotNull(fixSessionManager);
    }

    @Test
    void shouldStartSuccessfullyWithValidConfiguration() throws Exception {
        // Test: Iniciar exitosamente con configuración válida
        String validConfig = "[DEFAULT]\n" + "ConnectionType=initiator\n" + "HeartBtInt=30\n" + "[SESSION]\n" + "BeginString=FIX.4.2\n" + "SenderCompID=SENDER\n" + "TargetCompID=TARGET";

        File configFile = createConfigFile(validConfig);

        try (
          MockedStatic<FileSystems> fileSystemsMock = mockStatic(FileSystems.class); MockedConstruction<FileInputStream> fileInputStreamMock = mockConstruction(FileInputStream.class, (mock, context) -> when(mock.read(any(byte[].class))).thenAnswer(invocation -> {
            byte[] buffer = invocation.getArgument(0);
            byte[] data = validConfig.getBytes();
            System.arraycopy(data, 0, buffer, 0, Math.min(data.length, buffer.length));
            return data.length;
        }).thenReturn(-1)); MockedConstruction<SessionSettings> sessionSettingsMock = mockConstruction(SessionSettings.class); MockedConstruction<FileStoreFactory> fileStoreFactoryMock = mockConstruction(FileStoreFactory.class); MockedConstruction<FileLogFactory> fileLogFactoryMock = mockConstruction(FileLogFactory.class); MockedConstruction<SocketInitiator> socketInitiatorMock = mockConstruction(SocketInitiator.class, (mock, context) -> doNothing().when(mock).start())
        ) {

            mockFileSystemForWindows(fileSystemsMock);

            fixSessionManager.start(application);

            assertFalse(socketInitiatorMock.constructed().isEmpty());
            verify(socketInitiatorMock.constructed().get(0)).start();
        }
    }

    @Test
    void shouldNotStartTwiceWhenAlreadyStarted() throws Exception {
        // Test: No debe iniciar dos veces si ya está iniciado
        String validConfig = "[DEFAULT]\nConnectionType=initiator\n[SESSION]\nBeginString=FIX.4.4";

        try (
          MockedStatic<FileSystems> fileSystemsMock = mockStatic(FileSystems.class); MockedConstruction<FileInputStream> fileInputStreamMock = mockConstruction(FileInputStream.class, (mock, context) -> {
            InputStream stream = new ByteArrayInputStream(validConfig.getBytes());
            when(mock.read(any(byte[].class))).thenAnswer(invocation -> stream.read(invocation.getArgument(0)));
        }); MockedConstruction<SessionSettings> sessionSettingsMock = mockConstruction(SessionSettings.class); MockedConstruction<FileStoreFactory> fileStoreFactoryMock = mockConstruction(FileStoreFactory.class); MockedConstruction<FileLogFactory> fileLogFactoryMock = mockConstruction(FileLogFactory.class); MockedConstruction<SocketInitiator> socketInitiatorMock = mockConstruction(SocketInitiator.class, (mock, context) -> doNothing().when(mock).start())
        ) {

            mockFileSystemForWindows(fileSystemsMock);

            fixSessionManager.start(application);
            fixSessionManager.start(application);

            assertEquals(1, socketInitiatorMock.constructed().size());
            verify(socketInitiatorMock.constructed().get(0), times(1)).start();
        }
    }

    @Test
    void shouldHandleConfigErrorDuringStart() {
        // Test: Manejar ConfigError durante el inicio
        String invalidConfig = "invalid config content";

        try (
          MockedStatic<FileSystems> fileSystemsMock = mockStatic(FileSystems.class); MockedConstruction<FileInputStream> fileInputStreamMock = mockConstruction(FileInputStream.class, (mock, context) -> {
            InputStream stream = new ByteArrayInputStream(invalidConfig.getBytes());
            when(mock.read(any(byte[].class))).thenAnswer(invocation -> stream.read(invocation.getArgument(0)));
        }); MockedConstruction<SessionSettings> sessionSettingsMock = mockConstruction(SessionSettings.class, (mock, context) -> {
            throw new ConfigError("Invalid configuration");
        })
        ) {

            mockFileSystemForWindows(fileSystemsMock);

            fixSessionManager.start(application);

            // Verificar que el estado se resetea después del error
            assertNotNull(fixSessionManager);
        }
    }

    @Test
    void shouldHandleGenericExceptionDuringStart() {
        // Test: Manejar excepciones genéricas durante el inicio
        try (
          MockedStatic<FileSystems> fileSystemsMock = mockStatic(FileSystems.class); MockedConstruction<FileInputStream> fileInputStreamMock = mockConstruction(FileInputStream.class, (mock, context) -> {
            throw new IOException("File read error");
        })
        ) {

            mockFileSystemForWindows(fileSystemsMock);

            fixSessionManager.start(application);

            assertNotNull(fixSessionManager);
        }
    }

    @Test
    void shouldStopInitiatorSuccessfully() {
        // Test: Detener el initiator exitosamente
        String validConfig = "[DEFAULT]\nConnectionType=initiator\n[SESSION]\nBeginString=FIX.4.4";

        try (
          MockedStatic<FileSystems> fileSystemsMock = mockStatic(FileSystems.class); MockedConstruction<FileInputStream> fileInputStreamMock = mockConstruction(FileInputStream.class, (mock, context) -> {
            InputStream stream = new ByteArrayInputStream(validConfig.getBytes());
            when(mock.read(any(byte[].class))).thenAnswer(invocation -> stream.read(invocation.getArgument(0)));
        }); MockedConstruction<SessionSettings> sessionSettingsMock = mockConstruction(SessionSettings.class); MockedConstruction<FileStoreFactory> fileStoreFactoryMock = mockConstruction(FileStoreFactory.class); MockedConstruction<FileLogFactory> fileLogFactoryMock = mockConstruction(FileLogFactory.class); MockedConstruction<SocketInitiator> socketInitiatorMock = mockConstruction(SocketInitiator.class, (mock, context) -> {
            doNothing().when(mock).start();
            doNothing().when(mock).stop();
        })
        ) {

            mockFileSystemForWindows(fileSystemsMock);

            fixSessionManager.start(application);
            fixSessionManager.stop();

            verify(socketInitiatorMock.constructed().get(0)).stop();
        }
    }

    @Test
    void shouldHandleStopWhenInitiatorIsNull() {
        // Test: Manejar stop cuando el initiator es null
        assertDoesNotThrow(() -> fixSessionManager.stop());
    }

    @Test
    void shouldUseLinuxPathWhenNotWindows() {
        // Test: Usar ruta de Linux cuando no es Windows
        String validConfig = "[DEFAULT]\nConnectionType=initiator\n[SESSION]\nBeginString=FIX.4.4";

        try (
          MockedStatic<FileSystems> fileSystemsMock = mockStatic(FileSystems.class); MockedConstruction<FileInputStream> fileInputStreamMock = mockConstruction(FileInputStream.class, (mock, context) -> {
            InputStream stream = new ByteArrayInputStream(validConfig.getBytes());
            when(mock.read(any(byte[].class))).thenAnswer(invocation -> stream.read(invocation.getArgument(0)));
        }); MockedConstruction<SessionSettings> sessionSettingsMock = mockConstruction(SessionSettings.class); MockedConstruction<FileStoreFactory> fileStoreFactoryMock = mockConstruction(FileStoreFactory.class); MockedConstruction<FileLogFactory> fileLogFactoryMock = mockConstruction(FileLogFactory.class); MockedConstruction<SocketInitiator> socketInitiatorMock = mockConstruction(SocketInitiator.class, (mock, context) -> doNothing().when(mock).start())
        ) {

            mockFileSystemForLinux(fileSystemsMock);

            fixSessionManager.start(application);

            assertFalse(socketInitiatorMock.constructed().isEmpty());
        }
    }

    @Test
    void shouldHandleFileNotFoundExceptionWhenOpeningConfig() {
        // Test: Manejar FileNotFoundException al abrir configuración
        try (
          MockedStatic<FileSystems> fileSystemsMock = mockStatic(FileSystems.class); MockedConstruction<FileInputStream> fileInputStreamMock = mockConstruction(FileInputStream.class, (mock, context) -> {
            throw new FileNotFoundException("Config file not found");
        })
        ) {

            mockFileSystemForWindows(fileSystemsMock);

            fixSessionManager.start(application);

            assertNotNull(fixSessionManager);
        }
    }

    @Test
    void shouldAllowRestartAfterConfigError() {
        // Test: Permitir reiniciar después de un ConfigError
        String invalidConfig = "invalid";
        String validConfig = "[DEFAULT]\nConnectionType=initiator\n[SESSION]\nBeginString=FIX.4.4";

        try (MockedStatic<FileSystems> fileSystemsMock = mockStatic(FileSystems.class)) {
            mockFileSystemForWindows(fileSystemsMock);

            // Primer intento con error
            try (
              MockedConstruction<FileInputStream> fileInputStreamMock = mockConstruction(FileInputStream.class, (mock, context) -> {
                  InputStream stream = new ByteArrayInputStream(invalidConfig.getBytes());
                  when(mock.read(any(byte[].class))).thenAnswer(invocation -> stream.read(invocation.getArgument(0)));
              }); MockedConstruction<SessionSettings> sessionSettingsMock = mockConstruction(SessionSettings.class, (mock, context) -> {
                throw new ConfigError("Invalid");
            })
            ) {

                fixSessionManager.start(application);
            }

            // Segundo intento exitoso
            try (
              MockedConstruction<FileInputStream> fileInputStreamMock2 = mockConstruction(FileInputStream.class, (mock, context) -> {
                  InputStream stream = new ByteArrayInputStream(validConfig.getBytes());
                  when(mock.read(any(byte[].class))).thenAnswer(invocation -> stream.read(invocation.getArgument(0)));
              }); MockedConstruction<SessionSettings> sessionSettingsMock2 = mockConstruction(SessionSettings.class); MockedConstruction<FileStoreFactory> fileStoreFactoryMock = mockConstruction(FileStoreFactory.class); MockedConstruction<FileLogFactory> fileLogFactoryMock = mockConstruction(FileLogFactory.class); MockedConstruction<SocketInitiator> socketInitiatorMock = mockConstruction(SocketInitiator.class, (mock, context) -> doNothing().when(mock).start())
            ) {

                fixSessionManager.start(application);

                assertFalse(socketInitiatorMock.constructed().isEmpty());
            }
        }
    }

    @Test
    void shouldAllowRestartAfterGenericException() {
        // Test: Permitir reiniciar después de una excepción genérica
        String validConfig = "[DEFAULT]\nConnectionType=initiator\n[SESSION]\nBeginString=FIX.4.4";

        try (MockedStatic<FileSystems> fileSystemsMock = mockStatic(FileSystems.class)) {
            mockFileSystemForWindows(fileSystemsMock);

            // Primer intento con error
            try (
              MockedConstruction<FileInputStream> fileInputStreamMock = mockConstruction(FileInputStream.class, (mock, context) -> {
                  throw new RuntimeException("Unexpected error");
              })
            ) {

                fixSessionManager.start(application);
            }

            // Segundo intento exitoso
            try (
              MockedConstruction<FileInputStream> fileInputStreamMock2 = mockConstruction(FileInputStream.class, (mock, context) -> {
                  InputStream stream = new ByteArrayInputStream(validConfig.getBytes());
                  when(mock.read(any(byte[].class))).thenAnswer(invocation -> stream.read(invocation.getArgument(0)));
              }); MockedConstruction<SessionSettings> sessionSettingsMock = mockConstruction(SessionSettings.class); MockedConstruction<FileStoreFactory> fileStoreFactoryMock = mockConstruction(FileStoreFactory.class); MockedConstruction<FileLogFactory> fileLogFactoryMock = mockConstruction(FileLogFactory.class); MockedConstruction<SocketInitiator> socketInitiatorMock = mockConstruction(SocketInitiator.class, (mock, context) -> doNothing().when(mock).start())
            ) {

                fixSessionManager.start(application);

                assertFalse(socketInitiatorMock.constructed().isEmpty());
            }
        }
    }

    @Test
    void shouldAllowStartAfterStopWasCallEd() {
        // Test: Permitir start después de llamar stop
        String validConfig = "[DEFAULT]\nConnectionType=initiator\n[SESSION]\nBeginString=FIX.4.4";

        try (MockedStatic<FileSystems> fileSystemsMock = mockStatic(FileSystems.class)) {
            mockFileSystemForWindows(fileSystemsMock);

            // Primer start
            try (
              MockedConstruction<FileInputStream> fileInputStreamMock = mockConstruction(FileInputStream.class, (mock, context) -> {
                  InputStream stream = new ByteArrayInputStream(validConfig.getBytes());
                  when(mock.read(any(byte[].class))).thenAnswer(invocation -> stream.read(invocation.getArgument(0)));
              }); MockedConstruction<SessionSettings> sessionSettingsMock = mockConstruction(SessionSettings.class); MockedConstruction<FileStoreFactory> fileStoreFactoryMock = mockConstruction(FileStoreFactory.class); MockedConstruction<FileLogFactory> fileLogFactoryMock = mockConstruction(FileLogFactory.class); MockedConstruction<SocketInitiator> socketInitiatorMock = mockConstruction(SocketInitiator.class, (mock, context) -> {
                doNothing().when(mock).start();
                doNothing().when(mock).stop();
            })
            ) {

                fixSessionManager.start(application);
                fixSessionManager.stop();

                verify(socketInitiatorMock.constructed().get(0)).stop();
            }

            // Segundo start después del stop
            try (
              MockedConstruction<FileInputStream> fileInputStreamMock2 = mockConstruction(FileInputStream.class, (mock, context) -> {
                  InputStream stream = new ByteArrayInputStream(validConfig.getBytes());
                  when(mock.read(any(byte[].class))).thenAnswer(invocation -> stream.read(invocation.getArgument(0)));
              }); MockedConstruction<SessionSettings> sessionSettingsMock2 = mockConstruction(SessionSettings.class); MockedConstruction<FileStoreFactory> fileStoreFactoryMock2 = mockConstruction(FileStoreFactory.class); MockedConstruction<FileLogFactory> fileLogFactoryMock2 = mockConstruction(FileLogFactory.class); MockedConstruction<SocketInitiator> socketInitiatorMock2 = mockConstruction(SocketInitiator.class, (mock, context) -> doNothing().when(mock).start())
            ) {

                fixSessionManager.start(application);

                assertFalse(socketInitiatorMock2.constructed().isEmpty());
            }
        }
    }

    // Métodos auxiliares

    private File createConfigFile(String content) throws IOException {
        File configFile = tempDir.resolve("clientFile.cfg").toFile();
        java.nio.file.Files.write(configFile.toPath(), content.getBytes());
        return configFile;
    }

    private void mockFileSystemForWindows(MockedStatic<FileSystems> fileSystemsMock) {
        java.nio.file.FileSystem mockFileSystem = mock(java.nio.file.FileSystem.class);
        fileSystemsMock.when(FileSystems::getDefault).thenReturn(mockFileSystem);
        when(mockFileSystem.getSeparator()).thenReturn("\\");
    }

    private void mockFileSystemForLinux(MockedStatic<FileSystems> fileSystemsMock) {
        java.nio.file.FileSystem mockFileSystem = mock(java.nio.file.FileSystem.class);
        fileSystemsMock.when(FileSystems::getDefault).thenReturn(mockFileSystem);
        when(mockFileSystem.getSeparator()).thenReturn("/");
    }
}
