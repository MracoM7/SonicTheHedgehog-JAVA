package jsonic.view;

/** What the Controller sees of the View. */
public interface IView {

    public void render(IRenderSnapshot snapshot);

    public static IView getInstance() {
        return GameView.getInstance();
    }
}
