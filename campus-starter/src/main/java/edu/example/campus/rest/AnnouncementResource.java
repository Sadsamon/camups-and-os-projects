package edu.example.campus.rest;

import edu.example.campus.dto.Views;
import edu.example.campus.service.AnnouncementService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

@Path("/announcements")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class AnnouncementResource {
    @Inject private AnnouncementService service;
    @GET
    public List<Views.AnnouncementRow> latest() {
        return service.latest().stream().map(Views.AnnouncementRow::from).toList();
    }
}
