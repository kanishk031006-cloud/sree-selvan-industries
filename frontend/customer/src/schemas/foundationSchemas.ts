import { z } from "zod";

export const loginSchema = z.object({
  identifier: z
    .string()
    .trim()
    .min(3, "Enter a registered email address or mobile number"),
  password: z
    .string()
    .min(8, "Password must be at least 8 characters"),
});

export type LoginFormValues = z.infer<typeof loginSchema>;

export const guestEnquirySchema = z.object({
  fullName: z.string().trim().min(2, "Full name is required"),
  phone: z
    .string()
    .trim()
    .regex(/^[0-9+\-\s]{10,15}$/, "Enter a valid 10-digit mobile number"),
  productCategory: z.string().min(1, "Select a product category"),
  widthFt: z.coerce.number().positive("Width must be greater than 0"),
  heightFt: z.coerce.number().positive("Height must be greater than 0"),
  quantity: z.coerce.number().int().min(1, "Quantity must be at least 1"),
  deliveryAddress: z.string().trim().min(5, "Enter delivery location"),
  notes: z.string().optional(),
});

export type GuestEnquiryFormValues = z.infer<typeof guestEnquirySchema>;
