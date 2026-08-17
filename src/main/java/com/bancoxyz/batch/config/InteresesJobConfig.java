package com.bancoxyz.batch.config;

import com.bancoxyz.batch.model.InteresCsv;

import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import com.bancoxyz.batch.model.InteresCalculado;
import com.bancoxyz.batch.repository.InteresCalculadoRepository;

import org.springframework.batch.infrastructure.item.data.RepositoryItemWriter;
import org.springframework.batch.infrastructure.item.data.builder.RepositoryItemWriterBuilder;

import com.bancoxyz.batch.processor.InteresProcessor;

import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.transaction.PlatformTransactionManager;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;

import org.springframework.batch.infrastructure.repeat.RepeatStatus;

import java.math.BigDecimal;
import java.util.List;

@Configuration
public class InteresesJobConfig {

    @Bean
    public FlatFileItemReader<InteresCsv> interesReader() {

        return new FlatFileItemReaderBuilder<InteresCsv>()
                .name("interesReader")
                .resource(new ClassPathResource("data/intereses.csv"))
                .linesToSkip(1)
                .delimited()
                .names("cuentaId", "nombre", "saldo", "edad", "tipo")
                .targetType(InteresCsv.class)
                .build();
    }

    @Bean
    public RepositoryItemWriter<InteresCalculado> interesWriter(
            InteresCalculadoRepository repository) {

        return new RepositoryItemWriterBuilder<InteresCalculado>()
                .repository(repository)
                .methodName("save")
                .build();
    }

    @Bean
    public Step interesesStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            FlatFileItemReader<InteresCsv> interesReader,
            InteresProcessor processor,
            RepositoryItemWriter<InteresCalculado> interesWriter) {

        return new StepBuilder("interesesStep", jobRepository)
                .<InteresCsv, InteresCalculado>chunk(5)
                .transactionManager(transactionManager)
                .reader(interesReader)
                .processor(processor)
                .writer(interesWriter)
                .faultTolerant()
                .skip(IllegalArgumentException.class)
                .skipLimit(10)
                .build();
    }

    @Bean
    public Step resumenInteresesStep(
            JobRepository jobRepository,
            InteresCalculadoRepository repository) {

        return new StepBuilder("resumenInteresesStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {

                    List<InteresCalculado> resultados = repository.findAll();

                    long totalProcesadas = resultados.size();

                    long cuentasAhorro = resultados.stream()
                            .filter(i -> "ahorro".equals(i.getTipo()))
                            .count();

                    long cuentasPrestamo = resultados.stream()
                            .filter(i -> "prestamo".equals(i.getTipo()))
                            .count();

                    BigDecimal interesTotal = resultados.stream()
                            .map(InteresCalculado::getInteresCalculado)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    System.out.println("====================================");
                    System.out.println(" RESUMEN MENSUAL DE INTERESES");
                    System.out.println("====================================");
                    System.out.println("Cuentas procesadas: " + totalProcesadas);
                    System.out.println("Cuentas de ahorro: " + cuentasAhorro);
                    System.out.println("Cuentas de préstamo: " + cuentasPrestamo);
                    System.out.println("Interés total calculado: $" + interesTotal);
                    System.out.println("====================================");

                    return RepeatStatus.FINISHED;
                })
                .build();
    }

    @Bean
    public Job interesesJob(
            JobRepository jobRepository,
            Step interesesStep,
            Step resumenInteresesStep) {

        return new JobBuilder("interesesJob", jobRepository)
                .start(interesesStep)
                .next(resumenInteresesStep)
                .build();
    }
}