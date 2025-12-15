package co.com.bancolombia.config;

import co.com.bancolombia.config.SecretsDataSourceConfig.DbSecretRaw;
import co.com.bancolombia.secretsmanager.api.GenericManagerAsync;
import co.com.bancolombia.secretsmanager.api.exceptions.SecretException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedConstruction;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias para SecretsDataSourceConfig usando URLs ficticias ("fakeUrl") en lugar de cadenas JDBC reales.
 * Se cubren rutas felices, validaciones, manejo de errores y comportamiento de bloqueo sobre el Mono.
 */
@ExtendWith(MockitoExtension.class)
class SecretsDataSourceConfigTest {

    private SecretsDataSourceConfig config;

    @BeforeEach
    void setUp() {
        config = new SecretsDataSourceConfig();
    }

    /**
     * Construye un DbSecretRaw con valores arbitrarios (incluida la URL falsa).
     */
    private DbSecretRaw buildSecret(String host, String port, String dbname, String user, String pass, String url) {
        DbSecretRaw raw = new DbSecretRaw();
        raw.setHost(host);
        raw.setPort(port);
        raw.setDbname(dbname);
        raw.setUsername(user);
        raw.setPassword(pass);
        raw.setUrl(url);
        return raw;
    }

    /**
     * Mockea GenericManagerAsync para devolver un Mono.just(secret) cuando se llama getSecret(name,...).
     */
    private GenericManagerAsync mockSecretsReturning(String name, DbSecretRaw secret) throws SecretException {
        GenericManagerAsync secrets = mock(GenericManagerAsync.class);
        when(secrets.getSecret(eq(name), eq(DbSecretRaw.class))).thenReturn(Mono.just(secret));
        return secrets;
    }

    /**
     * Mockea GenericManagerAsync para devolver Mono.empty() simulando secreto inexistente/nulo.
     */
    private GenericManagerAsync mockSecretsEmpty(String name) throws SecretException {
        GenericManagerAsync secrets = mock(GenericManagerAsync.class);
        when(secrets.getSecret(eq(name), eq(DbSecretRaw.class))).thenReturn(Mono.empty());
        return secrets;
    }

    /**
     * Mockea GenericManagerAsync para lanzar SecretException al intentar recuperar el secreto.
     */
    private GenericManagerAsync mockSecretsThrowing(String name, String msg) throws SecretException {
        GenericManagerAsync secrets = mock(GenericManagerAsync.class);
        when(secrets.getSecret(eq(name), eq(DbSecretRaw.class))).thenThrow(new SecretException(msg));
        return secrets;
    }

    @Nested
    @DisplayName("dataSourceFromSecret()")
    class DataSourceFromSecretTests {

        /**
         * Camino feliz: el secreto trae una URL válida (fakeUrl).
         * Se debe construir un HikariDataSource con la configuración correcta.
         */
        @Test
        void shouldBuildPrimaryDataSourceWhenSecretHasValidUrl() throws Exception {
            GenericManagerAsync secrets = mockSecretsReturning(
                    "principalSecret",
                    buildSecret("h", "1521", "svc", "usr", "pwd", "fakeUrl")
            );

            List<HikariConfig> capturedConfigs = new ArrayList<>();
            try (MockedConstruction<HikariDataSource> mocked =
                         Mockito.mockConstruction(HikariDataSource.class, (mock, context) -> {
                             assertThat(context.arguments()).hasSize(1);
                             assertThat(context.arguments().get(0)).isInstanceOf(HikariConfig.class);
                             capturedConfigs.add((HikariConfig) context.arguments().get(0));
                         })) {

                DataSource ds = config.dataSourceFromSecret(
                        secrets,
                        "principalSecret",
                        "oracle.jdbc.OracleDriver",
                        "SERVICE"
                );

                // Se construyó exactamente un HikariDataSource
                assertThat(mocked.constructed()).hasSize(1);
                assertThat(ds).isInstanceOf(HikariDataSource.class);

                // Validamos la configuración con la que se construyó el pool
                assertThat(capturedConfigs).hasSize(1);
                HikariConfig cfg = capturedConfigs.get(0);

                assertThat(cfg.getJdbcUrl()).isEqualTo("fakeUrl");
                assertThat(cfg.getUsername()).isEqualTo("usr");
                assertThat(cfg.getPassword()).isEqualTo("pwd");
                assertThat(cfg.getDriverClassName()).isEqualTo("oracle.jdbc.OracleDriver");
            }

            // Validar interacción con el secrets manager
            verify(secrets).getSecret("principalSecret", DbSecretRaw.class);
            verifyNoMoreInteractions(secrets);
        }

        /**
         * Debe lanzar IllegalStateException si la URL viene null en el secreto.
         */
        @Test
        void shouldThrowWhenSecretUrlIsNull() throws Exception {
            GenericManagerAsync secrets = mockSecretsReturning(
                    "principalSecret",
                    buildSecret("h", "1521", "svc", "usr", "pwd", null)
            );

            assertThatThrownBy(() ->
                    config.dataSourceFromSecret(
                            secrets,
                            "principalSecret",
                            "oracle.jdbc.OracleDriver",
                            "SERVICE"
                    )
            )
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("El secreto principalSecretNO trae Url JDBC");
        }

        /**
         * Debe lanzar IllegalStateException si la URL viene en blanco (por ejemplo "   ").
         * Esto protege contra mutaciones que cambien isBlank() por isEmpty().
         */
        @Test
        void shouldThrowWhenSecretUrlIsBlank() throws Exception {
            GenericManagerAsync secrets = mockSecretsReturning(
                    "principalSecret",
                    buildSecret("h", "1521", "svc", "usr", "pwd", "   ")
            );

            assertThatThrownBy(() ->
                    config.dataSourceFromSecret(
                            secrets,
                            "principalSecret",
                            "oracle.jdbc.OracleDriver",
                            "SERVICE"
                    )
            )
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("El secreto principalSecretNO trae Url JDBC");
        }

        /**
         * Debe lanzar IllegalStateException con "vino nulo" si el secreto leído resulta nulo
         * (por ejemplo Mono.empty()).
         */
        @Test
        void shouldThrowWhenSecretIsNullFromManager() throws Exception {
            GenericManagerAsync secrets = mockSecretsEmpty("principalSecret");

            assertThatThrownBy(() ->
                    config.dataSourceFromSecret(
                            secrets,
                            "principalSecret",
                            "oracle.jdbc.OracleDriver",
                            "SERVICE"
                    )
            )
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("vino nulo");
        }

        /**
         * Debe envolver SecretException en IllegalStateException y preservar la causa.
         */
        @Test
        void shouldWrapSecretExceptionFromManager() throws Exception {
            GenericManagerAsync secrets = mockSecretsThrowing("principalSecret", "boom-secret");

            assertThatThrownBy(() ->
                    config.dataSourceFromSecret(
                            secrets,
                            "principalSecret",
                            "oracle.jdbc.OracleDriver",
                            "SERVICE"
                    )
            )
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Error leyendo secreto 'principalSecret'")
                    .cause()
                    .isInstanceOf(SecretException.class);
        }
    }

    @Nested
    @DisplayName("murexDataSourceFromSecret()")
    class MurexDataSourceFromSecretTests {

        /**
         * Camino feliz para el datasource Murex: valida poolName, maximumPoolSize, minimumIdle
         * y que use usuario/clave/url esperadas.
         */
        @Test
        void shouldBuildMurexDataSourceWithCustomPoolAndLimits() throws Exception {
            GenericManagerAsync secrets = mockSecretsReturning(
                    "mxSecret",
                    buildSecret("mxHost", "1522", "CAL", "mu", "mp", "fakeUrlMx")
            );

            List<HikariConfig> capturedConfigs = new ArrayList<>();
            try (MockedConstruction<HikariDataSource> mocked =
                         Mockito.mockConstruction(HikariDataSource.class, (mock, context) -> {
                             assertThat(context.arguments()).hasSize(1);
                             assertThat(context.arguments().get(0)).isInstanceOf(HikariConfig.class);
                             capturedConfigs.add((HikariConfig) context.arguments().get(0));
                         })) {

                DataSource ds = config.murexDataSourceFromSecret(
                        secrets,
                        "mxSecret",
                        "oracle.jdbc.OracleDriver",
                        "SERVICE"
                );

                assertThat(mocked.constructed()).hasSize(1);
                assertThat(ds).isInstanceOf(HikariDataSource.class);

                assertThat(capturedConfigs).hasSize(1);
                HikariConfig cfg = capturedConfigs.get(0);

                // Validamos propiedades de conexión
                assertThat(cfg.getJdbcUrl()).isEqualTo("fakeUrlMx");
                assertThat(cfg.getUsername()).isEqualTo("mu");
                assertThat(cfg.getPassword()).isEqualTo("mp");
                assertThat(cfg.getDriverClassName()).isEqualTo("oracle.jdbc.OracleDriver");

                // Validamos configuración específica del pool Murex
                assertThat(cfg.getPoolName()).isEqualTo("MurexCalendarPool");
                assertThat(cfg.getMaximumPoolSize()).isEqualTo(5);
                assertThat(cfg.getMinimumIdle()).isEqualTo(1);
            }

            verify(secrets).getSecret("mxSecret", DbSecretRaw.class);
            verifyNoMoreInteractions(secrets);
        }

        /**
         * Debe lanzar IllegalStateException si la URL Murex viene null.
         */
        @Test
        void shouldThrowWhenMurexSecretUrlIsNull() throws Exception {
            GenericManagerAsync secrets = mockSecretsReturning(
                    "mxSecret",
                    buildSecret("mxHost", "1522", "CAL", "mu", "mp", null)
            );

            assertThatThrownBy(() ->
                    config.murexDataSourceFromSecret(
                            secrets,
                            "mxSecret",
                            "oracle.jdbc.OracleDriver",
                            "SERVICE"
                    )
            )
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("El secreto mxSecret NO trae Url JDBC");
        }

        /**
         * Debe lanzar IllegalStateException si la URL Murex viene solo con espacios.
         */
        @Test
        void shouldThrowWhenMurexSecretUrlIsBlank() throws Exception {
            GenericManagerAsync secrets = mockSecretsReturning(
                    "mxSecret",
                    buildSecret("mxHost", "1522", "CAL", "mu", "mp", "   ")
            );

            assertThatThrownBy(() ->
                    config.murexDataSourceFromSecret(
                            secrets,
                            "mxSecret",
                            "oracle.jdbc.OracleDriver",
                            "SERVICE"
                    )
            )
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("El secreto mxSecret NO trae Url JDBC");
        }

        /**
         * Debe lanzar IllegalStateException con "vino nulo" si el secreto leído es nulo (Mono.empty()).
         */
        @Test
        void shouldThrowWhenMurexSecretIsNullFromManager() throws Exception {
            GenericManagerAsync secrets = mockSecretsEmpty("mxSecret");

            assertThatThrownBy(() ->
                    config.murexDataSourceFromSecret(
                            secrets,
                            "mxSecret",
                            "oracle.jdbc.OracleDriver",
                            "SERVICE"
                    )
            )
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("vino nulo");
        }

        /**
         * Debe envolver SecretException en IllegalStateException y preservar la causa.
         */
        @Test
        void shouldWrapSecretExceptionFromManagerInMurex() throws Exception {
            GenericManagerAsync secrets = mockSecretsThrowing("mxSecret", "boom-murex");

            assertThatThrownBy(() ->
                    config.murexDataSourceFromSecret(
                            secrets,
                            "mxSecret",
                            "oracle.jdbc.OracleDriver",
                            "SERVICE"
                    )
            )
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Error leyendo secreto 'mxSecret'")
                    .cause()
                    .isInstanceOf(SecretException.class);
        }
    }

    @Nested
    @DisplayName("DbSecretRaw POJO")
    class DbSecretRawPojoTests {

        /**
         * Verifica getters/setters generados por Lombok en DbSecretRaw.
         */
        @Test
        void shouldStoreAndExposeAllFields() {
            DbSecretRaw raw = new DbSecretRaw();
            raw.setHost("hostX");
            raw.setPort("1234");
            raw.setDbname("DBX");
            raw.setUsername("userX");
            raw.setPassword("passX");
            raw.setUrl("fakeUrlX");

            assertThat(raw.getHost()).isEqualTo("hostX");
            assertThat(raw.getPort()).isEqualTo("1234");
            assertThat(raw.getDbname()).isEqualTo("DBX");
            assertThat(raw.getUsername()).isEqualTo("userX");
            assertThat(raw.getPassword()).isEqualTo("passX");
            assertThat(raw.getUrl()).isEqualTo("fakeUrlX");
        }
    }

    @Nested
    @DisplayName("Internal timeout/block behavior")
    class TimeoutConstantTests {

        /**
         * Valida que el flujo secrets.getSecret(...).timeout(...).block() realmente bloquee el Mono
         * y permita construir el DataSource. Si un mutante elimina block(), esto debería fallar.
         */
        
        @Test
        void shouldApplyTimeoutAndBlockOnSecretRetrieval() throws Exception {
            @SuppressWarnings("unchecked")
            GenericManagerAsync secrets = mock(GenericManagerAsync.class);

            DbSecretRaw raw = buildSecret("h", "1521", "svc", "usr", "pwd", "fakeUrl");

            // Retornamos un Mono normal con el secreto válido
            when(secrets.getSecret(eq("principalSecret"), eq(DbSecretRaw.class)))
                    .thenReturn(Mono.just(raw));

            try (MockedConstruction<HikariDataSource> mocked =
                         Mockito.mockConstruction(HikariDataSource.class, (mock, context) -> {
                             // Validamos que el HikariDataSource se construye con un HikariConfig
                             assertThat(context.arguments()).hasSize(1);
                             assertThat(context.arguments().get(0)).isInstanceOf(HikariConfig.class);
                         })) {

                DataSource ds = config.dataSourceFromSecret(
                        secrets,
                        "principalSecret",
                        "oracle.jdbc.OracleDriver",
                        "SERVICE"
                );

                // Si .block() no se ejecutara en producción, 's' sería nulo y se lanzaría IllegalStateException
                // antes de crear el DataSource. Haber llegado aquí implica que el secreto se obtuvo correctamente.
                assertThat(ds).isInstanceOf(HikariDataSource.class);
                assertThat(mocked.constructed()).hasSize(1);

                // Se debe haber llamado exactamente una vez al secrets manager
                verify(secrets, times(1)).getSecret("principalSecret", DbSecretRaw.class);
                verifyNoMoreInteractions(secrets);
            }
        }
    }
}
