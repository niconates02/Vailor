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
		Collars.fit("sheepdog", "body", -4, 0, -13, 8, 7, 1);
		Collars.fit("hound", "body", -3.5F, 0, -14, 7, 7, 1);
		Collars.fit("terrier", "body", -3.5F, 0, -9, 7, 6, 1);
		Collars.fit("mountain_dog", "body", -5, 0, -16, 10, 9, 1);
		Collars.fit("doberman", "body/neck", -2, -2, -2, 4, 1, 4);
		Collars.fit("pomeranian", "body/neck", -2.5F, -0.6F, -2, 5, 1, 4);
		Collars.fit("stabyhoun", "body/neck", -2.5F, -1.2F, -2, 5, 1, 4);
		Collars.fit("husky", "body/neck", -3, -1.2F, -2, 6, 1, 4);
		Collars.fit("corgi", "body/neck", -2.5F, -1.2F, -2, 5, 1, 4);
		Collars.fit("dachshund", "body/neck", -1.5F, -1.2F, -1.5F, 3, 1, 3);
		Collars.fit("greyhound", "body/neck", -1.5F, -2, -1.5F, 3, 1, 3);
		Collars.fit("ferret", "whole/chest", -2, -2, -5.4F, 4, 4, 1);
		Collars.fit("red_panda", "body", -3, -5, -8.6F, 6, 6, 1);
		Collars.fit("fennec", "body", -2, -2, -3.6F, 4, 4, 1);
		Collars.fit("tortoise", "head", -1.5F, -1.5F, -1.9F, 3, 3, 1);
		Collars.fit("guinea_pig", "whole", -2.5F, -4.4F, -6.2F, 5, 5, 1);
		Collars.fit("hamster", "whole", -2, -3.4F, -3.7F, 4, 4, 1);
		Collars.fit("maine_coon", "head", -2.5F, -1, 0.7F, 5, 3, 1);
		Collars.fit("sphynx", "head", -2.5F, -1, 0.7F, 5, 3, 1);
		Collars.fit("bengal", "head", -2.5F, -1, 0.7F, 5, 3, 1);
		Collars.fit("scottish_fold", "head", -3, -1, 0.7F, 6, 3, 1);
		Collars.fit("lop_rabbit", "whole/head", -2.5F, -1, -0.3F, 5, 3, 1);
		Collars.fit("angora_rabbit", "whole/head", -3.5F, -1, 0, 7, 3.2F, 1);
		Collars.fit("hedgehog", "head", -2, -2, -0.6F, 4, 4, 1);
	}
}
