package com.bancoxyz.batch.processor;

import com.bancoxyz.batch.model.Transaccion;
import com.bancoxyz.batch.model.TransaccionCsv;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.Set;

@Component
public class TransaccionProcessor implements ItemProcessor<TransaccionCsv, Transaccion> {

    private final Set<String> registrosProcesados = new HashSet<>();

    @Override
    public Transaccion process(TransaccionCsv item) throws Exception {

        // Convertir ID
        Long id = Long.parseLong(item.getId());

        // Validar monto
        BigDecimal monto = new BigDecimal(item.getMonto());

        if (monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Monto inválido para transacción ID " + id
            );
        }

        // Validar tipo
        String tipo = item.getTipo().trim().toLowerCase();

        if (!tipo.equals("debito") && !tipo.equals("credito")) {
            throw new IllegalArgumentException(
                    "Tipo de transacción inválido para ID " + id
            );
        }

        // Validar y transformar fecha
        LocalDate fecha = convertirFecha(item.getFecha());

        // Detectar duplicados por fecha + monto + tipo
        String claveDuplicado = fecha + "|" + monto + "|" + tipo;

        if (!registrosProcesados.add(claveDuplicado)) {
            throw new IllegalArgumentException(
                    "Transacción duplicada detectada para ID " + id
            );
        }

        // Crear objeto limpio y validado
        return new Transaccion(
                id,
                fecha,
                monto,
                tipo
        );
    }

    private LocalDate convertirFecha(String fecha) {

        try {
            return LocalDate.parse(
                    fecha,
                    DateTimeFormatter.ISO_LOCAL_DATE
            );

        } catch (DateTimeParseException e) {

            try {
                return LocalDate.parse(
                        fecha,
                        DateTimeFormatter.ofPattern("yyyy/MM/dd")
                );

            } catch (DateTimeParseException ex) {

                throw new IllegalArgumentException(
                        "Formato de fecha inválido: " + fecha
                );
            }
        }
    }
}