
package app.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "fields")
@Getter
@Setter
@NoArgsConstructor
public class Field {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String type;

    private double xcoordinate;

    private double ycoordinate;

    @ManyToOne
    @JoinColumn(name = "game_board_id")
    private GameBoard gameBoard;

    public Field(String type, double xcoordinate, double ycoordinate) {
        this.type = type;
        this.xcoordinate = xcoordinate;
        this.ycoordinate = ycoordinate;
    }
}
