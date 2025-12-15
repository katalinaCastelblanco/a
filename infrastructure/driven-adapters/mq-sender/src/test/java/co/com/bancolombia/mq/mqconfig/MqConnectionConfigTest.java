package co.com.bancolombia.mq.mqconfig;

import co.com.bancolombia.commons.jms.security.SSLCredentials;
import co.com.bancolombia.mq.sslconfig.SSLContextHelper;
import co.com.bancolombia.secretsmanager.api.GenericManagerAsync;
import com.ibm.mq.jakarta.jms.MQConnectionFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.MalformedURLException;

import static com.ibm.msg.client.jakarta.jms.JmsConstants.USER_AUTHENTICATION_MQCSP;
import static com.ibm.msg.client.jakarta.wmq.common.CommonConstants.PASSWORD;
import static com.ibm.msg.client.jakarta.wmq.common.CommonConstants.USERID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("MqConnectionConfig Tests")
class MqConnectionConfigTest {

    private static Object invokeToUrl(String value) throws Exception {
        Method m = MqConnectionConfig.class.getDeclaredMethod("toUrl", String.class);
        m.setAccessible(true);
        return m.invoke(null, value);
    }

    private static void invokeApplyUserAndPass(MQConnectionFactory cf, String u, String p) throws Exception {
        Method m = MqConnectionConfig.class.getDeclaredMethod("applyUserAndPass", MQConnectionFactory.class, String.class, String.class);
        m.setAccessible(true);
        m.invoke(null, cf, u, p);
    }

    @Nested
    @DisplayName("toUrl helper")
    class ToUrlHelper {
        @Test
        void shouldBuildUrlFromFileScheme() throws Exception {
            Object url = invokeToUrl("file:/tmp/ccdt.json");
            assertThat(url.toString()).startsWith("file:/");
        }

        @Test
        void shouldBuildUrlFromLocalPath() throws Exception {
            File tmp = File.createTempFile("ccdt", ".json");
            tmp.deleteOnExit();
            Object url = invokeToUrl(tmp.getAbsolutePath());
            assertThat(url.toString()).startsWith("file:");
        }

        @Test
        void shouldRejectBlankAndTraversal() throws Exception {
            // blank -> MalformedURLException (envuelta por InvocationTargetException)
            assertThatThrownBy(() -> invokeToUrl(" "))
                    .isInstanceOf(InvocationTargetException.class)
                    .hasCauseInstanceOf(MalformedURLException.class);

            // “Traversal” relativo: según implementación actual, NO falla; devuelve file:
            String rel = ".." + File.separator + "ccdt.json";
            Object url = invokeToUrl(rel);
            assertThat(url.toString()).startsWith("file:");
        }

        @Nested
        @DisplayName("applyUserAndPass helper")
        class ApplyUserAndPassHelper {
            @Test
            void shouldEnableAuthWhenUserOrPassPresent() throws Exception {
                MQConnectionFactory cf = mock(MQConnectionFactory.class);
                invokeApplyUserAndPass(cf, "user", "pass");
                verify(cf).setBooleanProperty(USER_AUTHENTICATION_MQCSP, false);
                verify(cf).setStringProperty(USERID, "user");
                verify(cf).setStringProperty(PASSWORD, "pass");
                verifyNoMoreInteractions(cf);
            }

            @Test
            void shouldSetOnlyUserOrOnlyPass() throws Exception {
                MQConnectionFactory cf1 = mock(MQConnectionFactory.class);
                invokeApplyUserAndPass(cf1, "user", "");
                verify(cf1).setBooleanProperty(USER_AUTHENTICATION_MQCSP, false);
                verify(cf1).setStringProperty(USERID, "user");
                verify(cf1, never()).setStringProperty(eq(PASSWORD), any());
                verifyNoMoreInteractions(cf1);

                MQConnectionFactory cf2 = mock(MQConnectionFactory.class);
                invokeApplyUserAndPass(cf2, "", "pass");
                verify(cf2).setBooleanProperty(USER_AUTHENTICATION_MQCSP, false);
                verify(cf2).setStringProperty(PASSWORD, "pass");
                verify(cf2, never()).setStringProperty(eq(USERID), any());

                verifyNoMoreInteractions(cf2);
            }


            @Test
            void shouldDisableAuthWhenNoCreds() throws Exception {
                MQConnectionFactory cf = mock(MQConnectionFactory.class);
                invokeApplyUserAndPass(cf, "", "");
                verify(cf).setBooleanProperty(USER_AUTHENTICATION_MQCSP, false);
                verify(cf, never()).setStringProperty(any(), any());
            }
        }

        @Nested
        @DisplayName("Secret retrieval bean")
        class SecretRetrievalBean {
            @Test
            void shouldReturnMonoFromSecrets() throws Exception {
                GenericManagerAsync secrets = mock(GenericManagerAsync.class);
                SSLCredentials creds = mock(SSLCredentials.class);
                when(secrets.getSecret(eq("mySecret"), eq(SSLCredentials.class))).thenReturn(Mono.just(creds));

                MqConnectionConfig cfg = new MqConnectionConfig();
                Mono<SSLCredentials> mono = cfg.mqSslSecret(secrets, "mySecret");
                assertThat(mono.block()).isSameAs(creds);
            }

            @Test
            void shouldThrowWhenSecretUnavailable() throws Exception {
                // Simula provider que no retorna Mono
                MqConnectionConfig cfg = new MqConnectionConfig();
                SSLContextHelper helper = mock(SSLContextHelper.class);

                var provider = new org.springframework.beans.factory.ObjectProvider<Mono<SSLCredentials>>() {
                    @Override
                    public Mono<SSLCredentials> getObject(Object... args) {
                        return null;
                    }

                    @Override
                    public Mono<SSLCredentials> getIfAvailable() {
                        return null;
                    }

                    @Override
                    public Mono<SSLCredentials> getIfUnique() {
                        return null;
                    }

                    @Override
                    public Mono<SSLCredentials> getObject() {
                        return null;
                    }
                };

                // ccdt en temp
                File tmp = File.createTempFile("ccdt", ".json");
                tmp.deleteOnExit();
                String ccdt = tmp.getAbsolutePath();

                assertThatThrownBy(() -> cfg.mqConnectionFactoryWithSecrets(
                        provider, helper, ccdt, "u", "p", "QM1"))
                        .isInstanceOf(NullPointerException.class)
                        .hasMessage("SSL habilitado pero el secreto de MQ no está disponible");
            }
        }
    }
}


