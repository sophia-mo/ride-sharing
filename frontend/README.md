# Getting Started with Create React App

This project was bootstrapped with [Create React App](https://github.com/facebook/create-react-app).

## Available Scripts

In the project directory, you can run:

### `npm start`

Runs the app in the development mode.\
Open [http://localhost:3000](http://localhost:3000) to view it in your browser.

The page will reload when you make changes.\
You may also see any lint errors in the console.

### `npm run build`

Builds the app for production to the `build` folder.\
It correctly bundles React in production mode and optimizes the build for the best performance.

The build is minified and the filenames include the hashes.\
Your app is ready to be deployed!

See the section about [deployment](https://facebook.github.io/create-react-app/docs/deployment) for more information.

### `npm run eject`

**Note: this is a one-way operation. Once you `eject`, you can't go back!**

If you aren't satisfied with the build tool and configuration choices, you can `eject` at any time. This command will remove the single build dependency from your project.

Instead, it will copy all the configuration files and the transitive dependencies (webpack, Babel, ESLint, etc) right into your project so you have full control over them. All of the commands except `eject` will still work, but they will point to the copied scripts so you can tweak them. At this point you're on your own.

You don't have to ever use `eject`. The curated feature set is suitable for small and middle deployments, and you shouldn't feel obligated to use this feature. However we understand that this tool wouldn't be useful if you couldn't customize it when you are ready for it.


# API Configuration

`config/api.js` contains the centralized API configuration for the Gang of Four application.

## Usage

Import the API endpoints in your components:

```javascript
import { API_ENDPOINTS, API_BASE_URL } from '../config/api';

// Use predefined endpoints
const response = await fetch(API_ENDPOINTS.AUTH.LOGIN, { /* options */ });

// Or use base URL for custom endpoints
const response = await fetch(`${API_BASE_URL}/custom-endpoint`, { /* options */ });
```

## Available Endpoints

- **AUTH**: Login, Register, Logout, User info, Status
- **DRIVER**: Availability, Driver management
- **RIDER**: Rider management, Rides

## Environment Configuration

The API automatically switches between:
- **Development**: `http://localhost:8080/api`
- **Production**: `https://gof-api.onrender.com/api`

Based on `REACT_APP_ENVIRONMENT` or `NODE_ENV` environment variables.