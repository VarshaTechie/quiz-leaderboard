import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

public class QuizApp {

    private static final String BASE_URL =
            "https://devapigw.vidalhealthtpa.com/srm-quiz-task";

    private static final String REG_NO = "2024CS101"; // replace with yours
    private static final int TOTAL_POLLS = 10;
    private static final int DELAY_MS = 5000;

    private static final Set<String> processedEvents = new HashSet<>();
    private static final Map<String, Integer> participantScores = new HashMap<>();

    private static final ObjectMapper mapper = new ObjectMapper();

    public static void main(String[] args) {

        HttpClient client = HttpClient.newHttpClient();

        System.out.println("Starting Quiz Leaderboard System...");
        System.out.println("----------------------------------");

        // Poll API 10 times
        for (int i = 0; i < TOTAL_POLLS; i++) {
            try {
                System.out.println("Polling: " + i);

                QuizResponse response = fetchPoll(client, i);

                processEvents(response.events);

                if (i < TOTAL_POLLS - 1) {
                    System.out.println("Waiting 5 seconds...");
                    Thread.sleep(DELAY_MS);
                }

            } catch (Exception e) {
                System.out.println("Error in poll " + i + ": " + e.getMessage());
            }
        }

        // Generate leaderboard
        List<LeaderboardEntry> leaderboard = generateLeaderboard();

        System.out.println("\nFinal Leaderboard:");
        for (LeaderboardEntry entry : leaderboard) {
            System.out.println(entry.participant + " -> " + entry.totalScore);
        }

        int totalScore = leaderboard.stream()
                .mapToInt(entry -> entry.totalScore)
                .sum();

        System.out.println("Total Score: " + totalScore);

        // Submit final leaderboard
        submitLeaderboard(client, leaderboard);
    }

    // Fetch poll response
    private static QuizResponse fetchPoll(HttpClient client, int pollIndex) throws Exception {

        String url = BASE_URL +
                "/quiz/messages?regNo=" + REG_NO +
                "&poll=" + pollIndex;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        HttpResponse<String> response =
                client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                    "GET failed: " + response.statusCode()
            );
        }

        return mapper.readValue(response.body(), QuizResponse.class);
    }

    // Process events and remove duplicates
    private static void processEvents(List<Event> events) {

        int added = 0;
        int duplicates = 0;

        for (Event event : events) {

            String uniqueKey =
                    event.roundId + "_" + event.participant;

            if (!processedEvents.contains(uniqueKey)) {
                processedEvents.add(uniqueKey);

                participantScores.put(
                        event.participant,
                        participantScores.getOrDefault(
                                event.participant, 0
                        ) + event.score
                );

                added++;
            } else {
                duplicates++;
            }
        }

        System.out.println(
                "Added: " + added +
                ", Duplicates ignored: " + duplicates
        );
    }

    // Generate sorted leaderboard
    private static List<LeaderboardEntry> generateLeaderboard() {

        return participantScores.entrySet()
                .stream()
                .map(entry ->
                        new LeaderboardEntry(
                                entry.getKey(),
                                entry.getValue()
                        )
                )
                .sorted((a, b) ->
                        b.totalScore - a.totalScore
                )
                .collect(Collectors.toList());
    }

    // Submit leaderboard
    private static void submitLeaderboard(
            HttpClient client,
            List<LeaderboardEntry> leaderboard
    ) {
        try {

            SubmissionRequest requestBody =
                    new SubmissionRequest(
                            REG_NO,
                            leaderboard
                    );

            String jsonPayload =
                    mapper.writeValueAsString(requestBody);

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(
                                    URI.create(
                                            BASE_URL +
                                            "/quiz/submit"
                                    )
                            )
                            .header(
                                    "Content-Type",
                                    "application/json"
                            )
                            .POST(
                                    HttpRequest
                                            .BodyPublishers
                                            .ofString(jsonPayload)
                            )
                            .build();

            HttpResponse<String> response =
                    client.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            System.out.println("\nSubmission Response:");
            System.out.println(
                    "Status: " +
                    response.statusCode()
            );
            System.out.println(response.body());

        } catch (Exception e) {
            System.out.println(
                    "Submission failed: " +
                    e.getMessage()
            );
        }
    }

    // ---------------- DTO Classes ----------------

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class QuizResponse {
        public String regNo;
        public String setId;
        public int pollIndex;
        public List<Event> events;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class Event {
        public String roundId;
        public String participant;
        public int score;
    }

    static class LeaderboardEntry {
        public String participant;
        public int totalScore;

        public LeaderboardEntry() {}

        public LeaderboardEntry(
                String participant,
                int totalScore
        ) {
            this.participant = participant;
            this.totalScore = totalScore;
        }
    }

    static class SubmissionRequest {
        public String regNo;
        public List<LeaderboardEntry> leaderboard;

        public SubmissionRequest() {}

        public SubmissionRequest(
                String regNo,
                List<LeaderboardEntry> leaderboard
        ) {
            this.regNo = regNo;
            this.leaderboard = leaderboard;
        }
    }
}
