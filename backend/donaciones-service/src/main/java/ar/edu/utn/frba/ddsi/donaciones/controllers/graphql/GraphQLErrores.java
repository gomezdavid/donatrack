package ar.edu.utn.frba.ddsi.donaciones.controllers.graphql;

import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

// el equivalente al GlobalExceptionHandler para graphql: en vez de un status http el error
// viaja en "errors" con su tipo (FORBIDDEN, BAD_REQUEST, NOT_FOUND) y el mensaje en castellano.
// Lo que no esta aca sale como INTERNAL_ERROR sin detalles
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GraphQLErrores extends DataFetcherExceptionResolverAdapter {

    @Override
    protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
        ErrorType tipo;
        if (ex instanceof AccessDeniedException)
            tipo = ErrorType.FORBIDDEN;
        else if (ex instanceof BadRequestException || ex instanceof BusinessException || ex instanceof IllegalArgumentException)
            tipo = ErrorType.BAD_REQUEST;
        else if (ex instanceof ResourceNotFoundException)
            tipo = ErrorType.NOT_FOUND;
        else
            return null;

        return GraphqlErrorBuilder.newError(env)
                .errorType(tipo)
                .message(ex.getMessage())
                .build();
    }
}
