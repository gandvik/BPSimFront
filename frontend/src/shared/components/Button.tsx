import { Button as MuiButton, type ButtonProps as MuiButtonProps } from '@mui/material';

export type ButtonProps = MuiButtonProps;

export const Button = ({
    variant = 'contained',
    children,
    ...props
}: ButtonProps) => {
    return (
        <MuiButton variant={variant} {...props}>
            {children}
        </MuiButton>
    );
};