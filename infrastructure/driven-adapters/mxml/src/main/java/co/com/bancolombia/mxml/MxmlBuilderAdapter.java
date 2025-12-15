package co.com.bancolombia.mxml;


import co.com.bancolombia.model.executionreport.ExecutionReport;
import co.com.bancolombia.model.trade.Instrument;
import co.com.bancolombia.model.trade.TraderInfo;
import co.com.bancolombia.model.trade.Typology;
import co.com.bancolombia.usecase.processexecutionreport.port.out.MxmlBuilderPort;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.Marshaller;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class MxmlBuilderAdapter implements MxmlBuilderPort {
    private final MxmlMapper mapper;
    private final JAXBContext jaxbContext;

    @Override
    public Mono<String> build (ExecutionReport report,
                               Instrument instrument,
                               TraderInfo trader,
                               Typology typology,
                               LocalDate settlementDate,
                               int workingDays) {
        return Mono.fromCallable(() -> {
            var mx = mapper.map(new MxmlMapper.MapArgs(
                    report, instrument, trader, typology, settlementDate
            ));
            var sw = new java.io.StringWriter();
            var marshaller = jaxbContext.createMarshaller();
            marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
            marshaller.marshal(mx, sw);
            return sw.toString();
        });
    }
}