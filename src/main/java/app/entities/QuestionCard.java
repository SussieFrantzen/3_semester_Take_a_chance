
package app.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "question_cards",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_question_card_fingerprint",
                        columnNames = "fingerprint"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class QuestionCard {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "card_deck_id", nullable = false)
    private CardDeck cardDeck;

    @Column(nullable = false, length = 100)
    private String subject;

    @Column(nullable = false, length = 1000)
    private String question;

    @Column(nullable = false, length = 100)
    private String groupName = "QuestionCard";

    @Column(nullable = false, length = 20)
    private String ageGroup;

    @ElementCollection
    @CollectionTable(
            name = "question_card_answers",
            joinColumns = @JoinColumn(name = "question_card_id")
    )
    @Column(name = "answer", nullable = false, length = 500)
    private List<String> answers = new ArrayList<>();

    @Column(nullable = false, length = 20)
    private String difficulty;

    @Column(nullable = false, length = 64)
    private String fingerprint;
}
