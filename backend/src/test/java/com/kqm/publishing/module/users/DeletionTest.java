package com.kqm.publishing.module.users;

import com.kqm.publishing.common.exception.AppException;
import com.kqm.publishing.infrastructure.persistence.mongo.document.UserDoc;
import com.kqm.publishing.infrastructure.persistence.mongo.repository.*;
import com.kqm.publishing.module.users.controller.DeletionAdminController;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class DeletionTest {
    final MongoTemplate mongo = mock(MongoTemplate.class);
    final UserMongoRepository users = mock(UserMongoRepository.class);
    final DeletionAdminController controller = new DeletionAdminController(mongo, users,
        mock(BookMongoRepository.class), mock(ReviewMongoRepository.class));
    final Map<String,String> verified = Map.of("email","demo@example.org","verified","yes");

    UserDoc setup() {
        UserDoc user = new UserDoc();
        user.setEmail("demo@example.org");
        user.setId("u");
        when(users.findById("u")).thenReturn(Optional.of(user));
        return user;
    }

    @Test void requiresVerifiedOwnerAndPendingRequest() {
        setup();
        assertThrows(AppException.class, () -> controller.process("u","complete",verified));
        assertThrows(AppException.class, () -> controller.process("u","request",Map.of("email","other@example.org","verified","yes")));
        verifyNoInteractions(mongo);
        verify(users,never()).deleteById(any());
    }

    @Test void processesReaderDataWithoutRemovingPayments() {
        UserDoc user = setup();
        controller.process("u","request",verified);
        assertNotNull(user.getDeletionRequestedAt());
        controller.process("u","complete",verified);
        verify(mongo).remove(any(Query.class),eq("device_registrations"));
        verify(mongo).remove(any(Query.class),eq("reviews"));
        verify(mongo).remove(any(Query.class),eq("user_profiles"));
        verify(mongo,never()).remove(any(Query.class),eq("orders"));
        verify(mongo,never()).remove(any(Query.class),eq("payments"));
        verify(users).deleteById("u");
    }

    @Test void interruptedRemovalStaysLockedForRetry() {
        UserDoc user = setup();
        controller.process("u","request",verified);
        when(mongo.remove(any(Query.class),eq("notes"))).thenThrow(new IllegalStateException());
        assertThrows(IllegalStateException.class, () -> controller.process("u","complete",verified));
        assertEquals("DELETING",user.getStatus());
        verify(users,never()).deleteById(any());
    }
}
