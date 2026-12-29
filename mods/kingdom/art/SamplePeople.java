import com.vailor.kingdom.domain.person.Looks;
import java.util.Random;

/** Prints random people, chosen by the mod's own rules, for people.py. Run with the compiled classes on the class path. */
public final class SamplePeople {
	public static void main(String[] args) {
		var random = new Random(Long.parseLong(args[1]));
		for (int i = 0; i < Integer.parseInt(args[0]); i++) {
			System.out.println(Looks.random(random, Looks.Style.values()[random.nextInt(2)]).encode());
		}
	}
}
