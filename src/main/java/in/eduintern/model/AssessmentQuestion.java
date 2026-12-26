package in.eduintern.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "assessment_questions", indexes = {
        @Index(name = "idx_questions_assessment", columnList = "assessment_id")
})
public class AssessmentQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assessment_id", nullable = false)
    @JsonIgnore
    private Assessment assessment;

    @Column(nullable = false, length = 1200)
    private String questionText;

    @Column(length = 1400)
    private String questionTextHi;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String optionsJson;

    @Column(columnDefinition = "TEXT")
    private String optionsHiJson;

    @Column(nullable = false)
    @JsonIgnore
    private Integer correctOptionIndex;

    @Column(length = 1000)
    @JsonIgnore
    private String explanation;

    @Column(nullable = false)
    private Integer marks = 1;

    @Column(nullable = false)
    private Integer questionOrder = 1;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Assessment getAssessment() { return assessment; }
    public void setAssessment(Assessment assessment) { this.assessment = assessment; }
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public String getQuestionTextHi() { return questionTextHi; }
    public void setQuestionTextHi(String questionTextHi) { this.questionTextHi = questionTextHi; }
    public String getOptionsJson() { return optionsJson; }
    public void setOptionsJson(String optionsJson) { this.optionsJson = optionsJson; }
    public String getOptionsHiJson() { return optionsHiJson; }
    public void setOptionsHiJson(String optionsHiJson) { this.optionsHiJson = optionsHiJson; }
    public Integer getCorrectOptionIndex() { return correctOptionIndex; }
    public void setCorrectOptionIndex(Integer correctOptionIndex) { this.correctOptionIndex = correctOptionIndex; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public Integer getMarks() { return marks; }
    public void setMarks(Integer marks) { this.marks = marks; }
    public Integer getQuestionOrder() { return questionOrder; }
    public void setQuestionOrder(Integer questionOrder) { this.questionOrder = questionOrder; }
}
