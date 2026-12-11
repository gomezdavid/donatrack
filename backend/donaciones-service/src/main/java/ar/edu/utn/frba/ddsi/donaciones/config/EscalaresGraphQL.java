package ar.edu.utn.frba.ddsi.donaciones.config;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.schema.Coercing;
import graphql.schema.CoercingParseLiteralException;
import graphql.schema.CoercingParseValueException;
import graphql.schema.CoercingSerializeException;
import graphql.schema.GraphQLScalarType;
import graphql.schema.idl.RuntimeWiring;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.function.Function;

// graphql solo trae String, Int, Float, Boolean e ID: las fechas van como escalares propios
// en formato ISO (2026-12-09 y 2026-12-09T10:30:00) para que los filtros por rango tengan tipo
@Component
public class EscalaresGraphQL implements RuntimeWiringConfigurer {

    public static final GraphQLScalarType FECHA = escalar(
            "Fecha", "fecha ISO (yyyy-MM-dd)", LocalDate.class, LocalDate::parse);

    public static final GraphQLScalarType FECHA_HORA = escalar(
            "FechaHora", "fecha y hora ISO (yyyy-MM-ddTHH:mm:ss)", LocalDateTime.class, LocalDateTime::parse);

    @Override
    public void configure(RuntimeWiring.Builder builder) {
        builder.scalar(FECHA).scalar(FECHA_HORA);
    }

    private static <T> GraphQLScalarType escalar(String nombre, String descripcion, Class<T> tipo, Function<String, T> parsear) {
        return GraphQLScalarType.newScalar()
                .name(nombre)
                .description(descripcion)
                .coercing(new Coercing<T, String>() {
                    @Override
                    public String serialize(Object valor, GraphQLContext contexto, Locale locale) {
                        if (tipo.isInstance(valor)) return valor.toString();
                        throw new CoercingSerializeException("se esperaba " + tipo.getSimpleName() + " y llego " + valor);
                    }

                    @Override
                    public T parseValue(Object valor, GraphQLContext contexto, Locale locale) {
                        if (tipo.isInstance(valor)) return tipo.cast(valor);
                        try {
                            return parsear.apply(String.valueOf(valor));
                        } catch (DateTimeParseException e) {
                            throw new CoercingParseValueException(nombre + " invalida: " + valor);
                        }
                    }

                    @Override
                    public T parseLiteral(Value<?> literal, CoercedVariables variables, GraphQLContext contexto, Locale locale) {
                        if (!(literal instanceof StringValue texto))
                            throw new CoercingParseLiteralException(nombre + " tiene que ir entre comillas");
                        try {
                            return parsear.apply(texto.getValue());
                        } catch (DateTimeParseException e) {
                            throw new CoercingParseLiteralException(nombre + " invalida: " + texto.getValue());
                        }
                    }

                    @Override
                    public Value<?> valueToLiteral(Object valor, GraphQLContext contexto, Locale locale) {
                        return StringValue.newStringValue(String.valueOf(valor)).build();
                    }
                })
                .build();
    }
}
