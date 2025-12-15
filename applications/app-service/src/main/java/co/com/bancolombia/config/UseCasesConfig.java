package co.com.bancolombia.config;


import co.com.bancolombia.model.user.trader.TraderIdResolver;
import co.com.bancolombia.usecase.processexecutionreport.ProcessExecutionReportService;
import co.com.bancolombia.usecase.processexecutionreport.SimlPairingService;
import co.com.bancolombia.usecase.processexecutionreport.port.in.ProcessExecutionReportUseCase;
import co.com.bancolombia.usecase.processexecutionreport.port.out.EventLogger;
import co.com.bancolombia.usecase.processexecutionreport.port.out.HomologationPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.MxmlBuilderPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.MxmlPublisherPort;
import co.com.bancolombia.usecase.processexecutionreport.port.out.SettlementDateResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCasesConfig {

    @Bean
    public ProcessExecutionReportUseCase processExecutionReportUseCase (
            SettlementDateResolver settlementDateResolver,
            HomologationPort homologationPort,
            MxmlBuilderPort mxmlBuilderPort,
            MxmlPublisherPort mxmlPublisherPort,
            EventLogger eventLogger,
            SimlPairingService simlPairing,
            TraderIdResolver traderIdResolver


    ) {
        return new ProcessExecutionReportService(
                settlementDateResolver,
                homologationPort,
                mxmlBuilderPort,
                mxmlPublisherPort,
                eventLogger,
                simlPairing,
                traderIdResolver

        );
    }


}