package com.bancoxyz.batch.config;

import com.bancoxyz.batch.model.TransaccionCsv;

import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import com.bancoxyz.batch.model.Transaccion;
import com.bancoxyz.batch.repository.TransaccionRepository;

import org.springframework.batch.infrastructure.item.data.RepositoryItemWriter;
import org.springframework.batch.infrastructure.item.data.builder.RepositoryItemWriterBuilder;

import com.bancoxyz.batch.processor.TransaccionProcessor;

import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;

import org.springframework.batch.infrastructure.repeat.RepeatStatus;

import java.math.BigDecimal;
import java.util.List;

import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Configuration
public class TransaccionesJobConfig {

    @Bean
    public FlatFileItemReader<TransaccionCsv> transaccionReader() {

        return new FlatFileItemReaderBuilder<TransaccionCsv>()
                .name("transaccionReader")
                .resource(new ClassPathResource("data/transacciones.csv"))
                .linesToSkip(1)
                .delimited()
                .names("id", "fecha", "monto", "tipo")
                .targetType(TransaccionCsv.class)
                .build();
    }

    @Bean
    public RepositoryItemWriter<Transaccion> transaccionWriter(
            TransaccionRepository repository) {

        return new RepositoryItemWriterBuilder<Transaccion>()
                .repository(repository)
                .methodName("save")
                .build();
    }

    @Bean
    public Step transaccionesStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            FlatFileItemReader<TransaccionCsv> transaccionReader,
            TransaccionProcessor processor,
            RepositoryItemWriter<Transaccion> transaccionWriter) {

        return new StepBuilder("transaccionesStep", jobRepository)
                .<TransaccionCsv, Transaccion>chunk(5)
                .transactionManager(transactionManager)
                .reader(transaccionReader)
                .processor(processor)
                .writer(transaccionWriter)
                .faultTolerant()
                .skip(IllegalArgumentException.class)
                .skipLimit(10)
                .build();
    }

    @Bean
    public Step resumenTransaccionesStep(
            JobRepository jobRepository,
            TransaccionRepository repository) {

        return new StepBuilder("resumenTransaccionesStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {

                    List<Transaccion> transacciones = repository.findAll();

                    long totalTransacciones = transacciones.size();

                    long anomaliasDetectadas = contribution.getStepExecution()
                            .getJobExecution()
                            .getStepExecutions()
                            .stream()
                            .filter(stepExecution ->
                                    "transaccionesStep".equals(stepExecution.getStepName()))
                            .mapToLong(stepExecution ->
                                    stepExecution.getProcessSkipCount())
                            .sum();


                    long totalDebitos = transacciones.stream()
                            .filter(t -> "debito".equals(t.getTipo()))
                            .count();

                    long totalCreditos = transacciones.stream()
                            .filter(t -> "credito".equals(t.getTipo()))
                            .count();

                    BigDecimal montoTotal = transacciones.stream()
                            .map(Transaccion::getMonto)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    Map<java.time.LocalDate, List<Transaccion>> transaccionesPorFecha =
                                transacciones.stream()
                                        .collect(Collectors.groupingBy(
                                                Transaccion::getFecha,
                                                TreeMap::new,
                                                Collectors.toList()
                                        ));

                    System.out.println("====================================");
                    System.out.println(" RESUMEN DIARIO DE TRANSACCIONES");
                    System.out.println("====================================");
                    System.out.println("Total procesadas: " + totalTransacciones);
                    System.out.println("Anomalías detectadas: " + anomaliasDetectadas);
                    System.out.println("Débitos: " + totalDebitos);
                    System.out.println("Créditos: " + totalCreditos);
                    System.out.println("Monto total: $" + montoTotal);
                    System.out.println("------------------------------------");
                    System.out.println(" DETALLE DIARIO");
                    System.out.println("------------------------------------");

                    transaccionesPorFecha.forEach((fecha, lista) -> {

                        long debitosDia = lista.stream()
                                .filter(t -> "debito".equals(t.getTipo()))
                                .count();

                        long creditosDia = lista.stream()
                                .filter(t -> "credito".equals(t.getTipo()))
                                .count();

                        BigDecimal montoDebitosDia = lista.stream()
                                .filter(t -> "debito".equals(t.getTipo()))
                                .map(Transaccion::getMonto)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                        BigDecimal montoCreditosDia = lista.stream()
                                .filter(t -> "credito".equals(t.getTipo()))
                                .map(Transaccion::getMonto)
                                .reduce(BigDecimal.ZERO, BigDecimal::add);

                        System.out.println(
                                fecha
                                        + " | Débitos: " + debitosDia
                                        + " ($" + montoDebitosDia + ")"
                                        + " | Créditos: " + creditosDia
                                        + " ($" + montoCreditosDia + ")"
                        );
                    });
                    System.out.println("====================================");

                    return RepeatStatus.FINISHED;
                })
                .build();
    }

    @Bean
    public Job transaccionesJob(
            JobRepository jobRepository,
            Step transaccionesStep,
            Step resumenTransaccionesStep) {

        return new JobBuilder("transaccionesJob", jobRepository)
                .start(transaccionesStep)
                .next(resumenTransaccionesStep)
                .build();
    }
}