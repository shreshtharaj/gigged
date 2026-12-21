package com.gigged.config;

import com.gigged.artist.model.ArtistProfile;
import com.gigged.artist.repository.ArtistProfileRepository;
import com.gigged.identity.model.Role;
import com.gigged.identity.model.UserAccount;
import com.gigged.identity.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Component
public class DemoDataInitializer implements ApplicationRunner {
    private final boolean enabled;
    private final UserRepository userRepository;
    private final ArtistProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataInitializer(
            @Value("${gigged.demo-data.enabled:true}") boolean enabled,
            UserRepository userRepository,
            ArtistProfileRepository profileRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.enabled = enabled;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) return;

        seed(new DemoArtist(
                "demo.mira@example.test", "Mira Sen", "Mira Sen",
                "Music", "Bengaluru", "Soul singer for acoustic sets, intimate rooms, and lively celebrations.",
                850000L, List.of("Soul", "Jazz"), List.of("Vocals"), List.of("Guitar", "Keys"),
                List.of("Acoustic soul", "Contemporary jazz"), List.of("https://samples.example.com/mira"),
                List.of(LocalDate.now().plusDays(14), LocalDate.now().plusDays(22)), true, "Bengaluru", 50,
                "Looking for a guitarist or keys player for a flexible acoustic set."
        ));
        seed(new DemoArtist(
                "demo.arjun@example.test", "Arjun Rao", "Arjun Rao",
                "Music", "Bengaluru", "Guitarist and arranger available for indie, jazz, and acoustic performances.",
                700000L, List.of("Indie", "Jazz"), List.of("Guitar", "Keys"), List.of("Vocals", "Percussion"),
                List.of("Indie pop", "Acoustic"), List.of("https://samples.example.com/arjun"),
                List.of(LocalDate.now().plusDays(14), LocalDate.now().plusDays(29)), true, "Bengaluru", 40,
                "Interested in a singer-led acoustic group and one-off event sets."
        ));
        seed(new DemoArtist(
                "demo.kiran@example.test", "Kiran Bose", "Kiran Bose",
                "Music", "Mysuru", "Percussionist for folk, fusion, and community performances.",
                500000L, List.of("Folk", "Fusion"), List.of("Percussion"), List.of("Guitar", "Flute"),
                List.of("Folk fusion"), List.of("https://samples.example.com/kiran"),
                List.of(LocalDate.now().plusDays(18)), true, "Mysuru", 60,
                "Open to short-notice fill-ins and collaborative event performances."
        ));
        seed(new DemoArtist(
                "demo.nritta@example.test", "Nritta Dance Studio", "Nritta Dance Studio",
                "Dance", "Bengaluru", "Classical and contemporary dance performers for cultural events.",
                1200000L, List.of("Classical", "Contemporary"), List.of("Dance"), List.of(),
                List.of(), List.of("https://samples.example.com/nritta"),
                List.of(LocalDate.now().plusDays(20)), false, null, null,
                null
        ));
        seed(new DemoArtist(
                "demo.paper-moons@example.test", "The Paper Moons", "The Paper Moons",
                "Music", "Bengaluru", "An indie band looking for a drummer for live sets.",
                900000L, List.of("Indie"), List.of("Vocals", "Guitar"), List.of("Drums"),
                List.of("Indie rock"), List.of("https://samples.example.com/paper-moons"),
                List.of(LocalDate.now().plusDays(30)), true, "Bengaluru", 35,
                "Looking for a drummer to join our live set."
        ));
    }

    private void seed(DemoArtist demo) {
        UserAccount owner = userRepository.findByEmail(demo.email()).orElseGet(() ->
                userRepository.saveAndFlush(new UserAccount(
                        demo.accountName(),
                        demo.email(),
                        randomUnusablePasswordHash(),
                        Role.ARTIST
                ))
        );

        if (owner.getRole() != Role.ARTIST || profileRepository.findByOwnerId(owner.getId()).isPresent()) return;

        ArtistProfile profile = new ArtistProfile(owner);
        profile.updateDetails(
                demo.displayName().toLowerCase(Locale.ROOT)
                        .replaceAll("[^a-z0-9._]+", "_")
                        .replaceAll("^[_\\.]+|[_\\.]+$", ""),
                demo.displayName(),
                demo.category(),
                demo.city(),
                demo.bio(),
                demo.startingPricePaise(),
                demo.genres(),
                demo.instruments(),
                demo.rolesSeeking(),
                demo.preferredStyles(),
                demo.sampleLinks(),
                demo.availableDates(),
                demo.openToCollaboration(),
                demo.collaborationCity(),
                demo.travelRadiusKm(),
                demo.collaborationNote()
        );
        profileRepository.saveAndFlush(profile);
    }

    private String randomUnusablePasswordHash() {
        return passwordEncoder.encode(UUID.randomUUID() + UUID.randomUUID().toString());
    }

    private record DemoArtist(
            String email,
            String accountName,
            String displayName,
            String category,
            String city,
            String bio,
            Long startingPricePaise,
            List<String> genres,
            List<String> instruments,
            List<String> rolesSeeking,
            List<String> preferredStyles,
            List<String> sampleLinks,
            List<LocalDate> availableDates,
            boolean openToCollaboration,
            String collaborationCity,
            Integer travelRadiusKm,
            String collaborationNote
    ) {
    }
}