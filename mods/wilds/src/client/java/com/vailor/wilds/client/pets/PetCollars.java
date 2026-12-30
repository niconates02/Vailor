package com.vailor.wilds.client.pets;

import com.vailor.wilds.client.kit.Collars;

/** Where every kind of pet, of any group, wears its collar. The preview tool reads this too. */
public final class PetCollars {
	private PetCollars() {
	}

	/** Numbers are a slice of the box they go round, as it stands in the model named beside them. */
	public static void register() {
		Collars.fit("monkey", "body", -2.5F, -4, -8.6F, 5, 5, 1);
		Collars.fit("raccoon", "body", -3.5F, -6, -8.6F, 7, 7, 1);
		Collars.fit("otter", "whole/chest", -2.5F, -2, -6.4F, 5, 4, 1);
		Collars.fit("owl", "body", -3.5F, 0.8F, -3, 7, 1, 6);
		Collars.fit("macaw", "body", -2.5F, 0.7F, -2.5F, 5, 1, 5);
		Collars.fit("toucan", "body", -2.5F, 0.7F, -2.5F, 5, 1, 5);
		Collars.fit("roadrunner", "body/neck", -1, -1.6F, -1, 2, 1, 2);
		Collars.fit("capybara", "body/head", -3, -5, -0.9F, 6, 7, 1);
		Collars.fit("bear", "body/head", -3.5F, -3, 1.2F, 7, 7, 1);
		Collars.fit("sheepdog", "body/neck", -2.5F, -2.6F, -2.5F, 5, 1, 5);
		Collars.fit("hound", "body/neck", -2, -3.2F, -2, 4, 1, 4);
		Collars.fit("terrier", "body/neck", -1.5F, -1.6F, -1.5F, 3, 1, 3);
		Collars.fit("mountain_dog", "body/neck", -3.5F, -2.4F, -3, 7, 1, 6);
		Collars.fit("ferret", "whole/chest", -2, -2, -5.4F, 4, 4, 1);
		Collars.fit("red_panda", "body", -3, -5, -8.6F, 6, 6, 1);
		Collars.fit("fennec", "body", -2, -2, -3.6F, 4, 4, 1);
		Collars.fit("tortoise", "head", -1.5F, -1.5F, -1.9F, 3, 3, 1);
		Collars.fit("guinea_pig", "whole", -2.5F, -4.4F, -6.2F, 5, 5, 1);
		Collars.fit("hamster", "whole", -2, -3.4F, -3.7F, 4, 4, 1);
		Collars.fit("hedgehog", "head", -2, -2, -0.6F, 4, 4, 1);
	}
}
