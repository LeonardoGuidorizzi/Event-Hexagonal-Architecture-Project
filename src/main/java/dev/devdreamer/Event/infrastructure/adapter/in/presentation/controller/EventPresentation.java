package dev.devdreamer.Event.infrastructure.adapter.in.presentation.controller;

import dev.devdreamer.Event.application.model.PageRequest;
import dev.devdreamer.Event.application.port.in.*;
import dev.devdreamer.Event.infrastructure.adapter.in.presentation.mapper.EventMapper;
import dev.devdreamer.Event.infrastructure.adapter.in.presentation.dto.CreateEventRequest;
import dev.devdreamer.Event.infrastructure.adapter.in.presentation.dto.EventResponse;
import dev.devdreamer.Event.infrastructure.adapter.in.presentation.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.micrometer.core.annotation.Timed;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;


@Controller
@RequestMapping("api/v1/event")
@Tag(name = "Events", description = "Create and manage events")
@SecurityRequirement(name = "bearerAuth")
public class EventPresentation {

    private final CreateEventUseCase createEventUseCase;
    private final PublishEventUseCase publishEventUseCase;
    private final CancelEventUseCase cancelEventUseCase;
    private final DeleteEventUseCase deleteEventUseCase;
    private final UpdateEventUseCase updateEventUseCase;
    private final ListEventsUseCase listEventsUseCase;
    private final SignUpForEventUseCase signUpForEventUseCase;
    private final EventMapper mapper;

    public EventPresentation(CreateEventUseCase createEventUseCase, ListEventsUseCase listEventsUseCase, PublishEventUseCase publishEventUseCase, CancelEventUseCase cancelEventUseCase, DeleteEventUseCase deleteEventUseCase, UpdateEventUseCase updateEventUseCase, SignUpForEventUseCase signUpForEventUseCase, EventMapper mapper) {
        this.createEventUseCase = createEventUseCase;
        this.publishEventUseCase = publishEventUseCase;
        this.cancelEventUseCase = cancelEventUseCase;
        this.deleteEventUseCase = deleteEventUseCase;
        this.updateEventUseCase = updateEventUseCase;
        this.listEventsUseCase = listEventsUseCase;
        this.signUpForEventUseCase = signUpForEventUseCase;
        this.mapper = mapper;
    }

    @PostMapping()
    @Operation(summary = "Create an event", description = "Creates an event using the supplied details.")
    @Timed(value = "event.create", description = "Time to create an event")
    public ResponseEntity<EventResponse> createEvent (@Valid @RequestBody CreateEventRequest request, JwtAuthenticationToken authentication){
        var command = mapper.toCommand(request, userId(authentication));
        var event = createEventUseCase.execute(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(mapper.toResponse(event));
    }

    @GetMapping("getAll")
    @Operation(summary = "Find all events", description = "Shows all events")
    @Timed(value = "event.getAll", description = "Time to find all events")
    public ResponseEntity<PageResponse<EventResponse>> getAllEvents(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ){
        var result = listEventsUseCase.execute(status, name, new PageRequest(page,size));
        var events = result.content().stream().map(mapper::toResponse).toList();
        var response = new PageResponse<>(
                events,
                result.page(),
                result.size(),
                result.total(),
                result.totalPages()
        );
        return ResponseEntity.ok(response);
    }


    @Timed(value = "event.publish", description = "Time to publish the event")
    @PostMapping("publish/{id}")
    @Operation(summary = "Publish an event", description = "Publishes the event identified by its ID.")
    public ResponseEntity<EventResponse> publishEvent(@PathVariable String id, JwtAuthenticationToken authentication){
        var event = publishEventUseCase.execute(id, userId(authentication));
        return ResponseEntity.status(HttpStatus.OK).body(mapper.toResponse(event));
    }

    @PostMapping("cancel/{id}")
    @Operation(summary = "Cancel an event", description = "Cancels the event identified by its ID.")
    @Timed(value = "event.cancel", description = "Time to cancel the event")
    public ResponseEntity<EventResponse> cancelEvent(@PathVariable String id, JwtAuthenticationToken authentication){
        var event = cancelEventUseCase.execute(id, userId(authentication));
        return ResponseEntity.status(HttpStatus.OK).body(mapper.toResponse(event));
    }

    @DeleteMapping("{id}")
    @Operation(summary = "Delete an event", description = "Deletes the event identified by its ID.")
    @Timed(value = "event.delete", description = "Time to delete the event")
    public ResponseEntity<Void> deleteEvent(@PathVariable String id, JwtAuthenticationToken authentication) {
        deleteEventUseCase.execute(id, userId(authentication));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("{id}")
    @Operation(summary = "Update an event", description = "Updates an event while it is in draft status.")
    @Timed(value = "event.update", description = "Time to update the event")
    public ResponseEntity<EventResponse> updateEvent(
            @PathVariable String id,
            @Valid @RequestBody CreateEventRequest request,
            JwtAuthenticationToken authentication
    ) {
        var event = updateEventUseCase.execute(id, mapper.toUpdateCommand(request), userId(authentication));
        return ResponseEntity.ok(mapper.toResponse(event));
    }

    @PostMapping("{id}/sign-up")
    @Transactional
    @Operation(summary = "Sign up for an event")
    @Timed(value = "event.publish", description = "Time to publish the event")
    public ResponseEntity<EventResponse> signUpForEvent(@PathVariable String id, JwtAuthenticationToken authentication) {
        var event = signUpForEventUseCase.execute(id, authentication.getToken().getSubject());
        return ResponseEntity.ok(mapper.toResponse(event));
    }

    private UUID userId(JwtAuthenticationToken authentication) {
        return UUID.fromString(authentication.getToken().getClaimAsString("user_id"));
    }


}
